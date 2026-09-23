# Payment Module — Technical Documentation

> **Classificação documental:** SUPPORT / REFERENCE / NEEDS REVIEW. Este arquivo descreve a cobrança existente e evolução planejada; não substitui a baseline de Refund aprovada nem o registro de conflitos.

## 1. Objetivo

O módulo `payment` isola estado e processamento de pagamento dos módulos Order e Sales. Consumidores conhecem `PaymentApi`; detalhes de Fake ou Mercado Pago ficam atrás de `PaymentProvider` interno.

## 2. Escopo e não escopo

### Incluído no MVP

- `Payment` e sua máquina de estados;
- `PaymentAttempt` para permitir tentativas independentes e idempotentes;
- provider `FAKE`;
- criação idempotente por referência;
- criação de tentativa assíncrona após o checkout;
- Outbox → SNS → SQS `payment-processing` para isolar a chamada externa;
- processamento imediato confiável para CounterSale com Fake;
- eventos Created/Approved/Rejected;
- consulta administrativa.

### Mercado Pago no MVP — configuração posterior

- `MercadoPagoPaymentProvider` usando **Checkout Transparente via Orders API**;
- cartão de crédito ou débito tokenizado no navegador por `MercadoPago.js`, sem PAN/CVV no SPACE-FIT;
- Pix com QR Code/copia-e-cola obtido de forma assíncrona;
- processamento da tentativa por worker SQS com idempotência no provider;
- webhook do tópico `order` com validação de assinatura;
- reconciliação consultando `GET /v1/orders/{id}`;
- a implementação faz parte do MVP. Enquanto a configuração necessária não estiver completa, o backend usa `FAKE`; ao fornecê-la, seleciona Mercado Pago automaticamente para checkout online.

### Fora do MVP

- Checkout Pro/Bricks, armazenamento de cartão e cartões salvos;
- refund, chargeback, disputa, assinatura e Point;

Payment não conhece OrderRepository, SalesRepository, estoque ou ticket.

## 3. Arquitetura

```text
com.spacefit.payment
├── PaymentApi
├── PaymentQueryApi
├── events
├── domain
│   └── payment
│       └── attempt
├── application
│   ├── create
│   ├── attempt
│   ├── process
│   ├── reconcile
│   └── query
├── infrastructure
│   ├── persistence
│   ├── messaging
│   └── provider
│       ├── fake
│       └── mercadopago
└── api
    ├── admin
    └── webhook
```

`PaymentProvider` é porta interna de application/infrastructure. Não colocar classes Mercado Pago no domínio.

## 4. Modelo de domínio

### Payment

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | aggregate |
| `referenceType` | PaymentReferenceType | sim | ORDER/COUNTER_SALE |
| `referenceId` | UUID | sim | ID externo |
| `provider` | PaymentProviderType | sim | resolvido no servidor: FAKE sem configuração completa; MERCADO_PAGO com configuração válida |
| `status` | PaymentStatus | sim | state machine |
| `amount` | BigDecimal | sim | `>0`, BRL |
| `currency` | String | sim | BRL |
| `failureCode` | String | não | allowlisted, sem payload sensível |
| `createdAt` | Instant | sim | UTC |
| `updatedAt` | Instant | sim | UTC |
| `version` | long | sim | optimistic/lock |

### PaymentAttempt

Cada `Payment` começa sem tentativas e pode receber várias ao longo do checkout. Isso permite nova tentativa após recusa sem alterar amount/currency nem criar outro pedido.

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | aggregate child e `X-Idempotency-Key` do provider |
| `paymentId` | UUID | sim | FK interna para Payment |
| `clientRequestId` | UUID | sim | deduplica timeout/duplo clique do frontend por Payment |
| `method` | PaymentMethod | sim | CREDIT_CARD/DEBIT_CARD/PIX com Mercado Pago; FAKE no checkout sem configuração e no CounterSale |
| `status` | PaymentAttemptStatus | sim | state machine própria |
| `externalOrderId` | String | não | ID da Order na Orders API; unique quando presente |
| `externalPaymentId` | String | não | ID da transação, quando retornado |
| `failureCode` | String | não | código allowlisted para UX/operacional |
| `providerExpiresAt` | Instant | não | vencimento de Pix/token/instrução quando aplicável |
| `createdAt` / `updatedAt` | Instant | sim | UTC |
| `version` | long | sim | optimistic locking |

O token de cartão é uma instrução efêmera, não atributo de domínio. Quando o processamento for enfileirado, ele deve ser persistido cifrado em storage interno de curta duração; a mensagem SQS carrega somente `attemptId`. Após consumo ou expiração, o ciphertext é removido.

### Enums/value objects

- `PaymentProviderType`: FAKE, MERCADO_PAGO (provider efetivo resolvido no servidor pela configuração).
- `PaymentStatus`: PENDING, APPROVED, REJECTED, CANCELLED, REFUNDED.
- `PaymentAttemptStatus`: QUEUED, PROCESSING, PENDING_PROVIDER, APPROVED, REJECTED, RETRYABLE_ERROR, CANCELLED.
- `PaymentMethod`: CREDIT_CARD, DEBIT_CARD, PIX, FAKE.
- `PaymentReferenceType`: ORDER, COUNTER_SALE.
- `PaymentAmount`: BigDecimal/currency BRL, scale 2.
- `ProviderResult`: pending/approved/rejected + IDs externos, instruções Pix allowlisted/expiração ou failure code mínimo.

## 5. UML

```plantuml
@startuml
title Payment Module

enum PaymentStatus { PENDING; APPROVED; REJECTED; CANCELLED; REFUNDED }
enum PaymentProviderType { FAKE; MERCADO_PAGO }
enum PaymentReferenceType { ORDER; COUNTER_SALE }
enum PaymentAttemptStatus { QUEUED; PROCESSING; PENDING_PROVIDER; APPROVED; REJECTED; RETRYABLE_ERROR; CANCELLED }

class Payment <<Aggregate>> {
  id: UUID
  referenceType: PaymentReferenceType
  referenceId: UUID
  provider: PaymentProviderType
  status: PaymentStatus
  amount: BigDecimal
  currency: String
  failureCode: String?
  createdAt: Instant
  updatedAt: Instant
  version: long
  +approve(result)
  +reject(reason)
  +cancelPending()
  +refund(result)
}

class PaymentAttempt {
  id: UUID
  paymentId: UUID
  clientRequestId: UUID
  method: PaymentMethod
  status: PaymentAttemptStatus
  externalOrderId: String?
  externalPaymentId: String?
  providerExpiresAt: Instant?
}

interface PaymentProvider {
  +process(command): ProviderResult
  +cancel(command): ProviderResult
  +refund(command): ProviderResult
}

class FakePaymentProvider
class MercadoPagoPaymentProvider

Payment --> PaymentStatus
Payment --> PaymentProviderType
Payment "1" *-- "0..*" PaymentAttempt
PaymentAttempt --> PaymentAttemptStatus
PaymentProvider <|.. FakePaymentProvider
PaymentProvider <|.. MercadoPagoPaymentProvider
@enduml
```

## 6. Máquina de estados

```text
PENDING -> APPROVED
PENDING -> REJECTED
PENDING -> CANCELLED
APPROVED -> REFUNDED   [futuro]

PaymentAttempt:
QUEUED -> PROCESSING
PROCESSING -> PENDING_PROVIDER
PROCESSING -> APPROVED
PROCESSING -> REJECTED
PROCESSING -> RETRYABLE_ERROR
RETRYABLE_ERROR -> QUEUED
PENDING_PROVIDER -> APPROVED
PENDING_PROVIDER -> REJECTED
```

REJECTED, CANCELLED e REFUNDED são terminais. Duplicata do mesmo resultado é no-op idempotente; resultado conflitante é `409`/alerta operacional.

### Regras de negócio consolidadas

1. Uma referência possui um Payment, e um Payment pode possuir múltiplas tentativas.
2. Amount/currency são imutáveis depois da criação.
3. Somente provider ativo processa.
4. Cliente não controla outcome.
5. Apenas Payment PENDING aceita novas tentativas; resultado remoto reconciliado, Fake síncrono ou cancelamento seguro podem encerrá-lo.
6. Resultado repetido igual é idempotente; resultado diferente é conflito.
7. Evento de resultado só existe depois da transição persistida.
8. Tentativa APPROVED aprova o Payment; tentativa REJECTED não encerra automaticamente o Payment quando a política permitir novo meio/tentativa.
9. Expiração da reserva, cancelamento explícito ou política terminal encerram o Payment pendente e publicam o fato correspondente.

### Política de múltiplas tentativas no domínio

- `(paymentId, clientRequestId)` identifica a solicitação do cliente. Repetir o mesmo ID e método devolve a tentativa existente, inclusive após resultado terminal, mesmo que o servidor tenha gerado outro `attemptId` provisório no replay; trocar o método gera conflito.
- Uma nova solicitação exige `Payment` PENDING e nenhuma tentativa ativa (`QUEUED`, `PROCESSING`, `PENDING_PROVIDER` ou `RETRYABLE_ERROR`). `RETRYABLE_ERROR` volta a `QUEUED` com o **mesmo** `attemptId`, preservando a chave de idempotência do provider; não libera outra tentativa.
- `REJECTED` e `CANCELLED` encerram apenas a tentativa. `REJECTED` comercial não rejeita automaticamente o `Payment`; uma nova tentativa pode usar outro método. `APPROVED` aprova o `Payment` e impede novas tentativas.
- `Payment` terminal (`APPROVED`, `REJECTED` ou `CANCELLED`) nunca aceita novo `clientRequestId`. O mesmo ID ainda retorna a tentativa existente para replay de leitura, sem nova cobrança. A referência comercial mantém o mesmo Payment terminal; retry após `Payment` terminal exige uma nova referência comercial, decidida pelo módulo dono.
- `cancelPending` encerra um Payment sem tentativa ativa ou cancela atomicamente uma tentativa `QUEUED` que nunca iniciou processamento. `PROCESSING`, `PENDING_PROVIDER`, `RETRYABLE_ERROR` e uma tentativa reenfileirada após erro técnico bloqueiam o cancelamento local até reconciliação segura; expiração de reserva ou DLQ não prova que o provider deixou de cobrar. `RETRYABLE_ERROR` só pode ser reenfileirado com o mesmo `attemptId`. Uma tentativa `REJECTED` já resolvida permite cancelar o Payment pendente.
- O método é compatível com o provider selecionado pelo servidor: `FAKE` usa somente `FAKE`; Mercado Pago usa `CREDIT_CARD`, `DEBIT_CARD` ou `PIX`. CounterSale usa `FAKE` neste MVP. A ausência de configuração do Mercado Pago continua selecionando `FAKE` no servidor.
- Resultado duplicado idêntico é no-op; resultado terminal divergente é conflito. IDs externos conhecidos não podem ser trocados numa tentativa. Somente códigos de falha allowlisted são mantidos; token de cartão e payload bruto não entram no domínio.
- O agregado verifica ownership, IDs de tentativa e solicitação únicos, no máximo uma tentativa ativa e coerência de aprovação ao restaurar. A unicidade concorrente entre transações e entre pagamentos depende das constraints da migration futura.

## 7. PaymentProvider

O provider é executado pelo consumer `payment-processing`, fora da requisição HTTP e fora de transação longa. Seu contrato recebe:

- attemptId como idempotency key;
- amount/currency;
- referenceType/referenceId;
- correlationId;
- método e instrução efêmera já validada, sem entity.

Retorna resultado tipado. `PENDING` pode carregar instruções Pix allowlisted e expiração; apenas APPROVED/REJECTED encerram a tentativa. Provider não atualiza Order/Stock.

### FakePaymentProvider

- O bean é sempre registrado. Nesta etapa, o resolver seleciona FAKE; a seleção automática do Mercado Pago quando sua configuração estiver completa faz parte do adapter futuro.
- `spacefit.payment.fake.mode` (ou `SPACEFIT_PAYMENT_FAKE_MODE`) controla o resultado no servidor. O padrão é `ALWAYS_APPROVE`; os demais modos são `ALWAYS_REJECT`, `ALWAYS_RETRYABLE_ERROR` e `FAIL_ONCE_THEN_APPROVE`.
- O contrato recebe uma chave idempotente: `attemptId` no processamento assíncrono ou `paymentId` no CounterSale síncrono. O `externalPaymentId` é `fake-` seguido dessa chave. Mesmo comando e chave retornam o mesmo resultado em um processo; a mesma chave com outro Payment, referência, valor, moeda ou método gera conflito.
- `ALWAYS_REJECT` retorna `REJECTED` com `DECLINED`. Os modos de erro lançam exceção transitória, sem transformar falha técnica em recusa comercial. `FAIL_ONCE_THEN_APPROVE` conta a primeira chamada por chave na instância em memória, portanto reiniciar a aplicação reinicia essa simulação.
- Não há chamada de rede, dado de cartão ou campo público para escolher aprovação/recusa. O handler local `payment.attempt-requested` processa tentativas Fake; o adapter Mercado Pago e o transporte SQS continuam em suas tasks.

Cliente não escolhe “aprovar” no request.

### MercadoPagoPaymentProvider

O adapter implementa Checkout Transparente pela Orders API. O formulário permanece no storefront, mas os campos seguros de cartão são tokenizados por `MercadoPago.js`:

- permanece pré-configurado no código; sem configuração completa, o checkout usa FAKE. Com configuração completa e válida, Mercado Pago é selecionado sem uma flag adicional;
- usa `attemptId` em `X-Idempotency-Key` e `external_reference`;
- o frontend envia apenas token, método, parcelas/emissor e identificação mínima; PAN/CVV nunca passam pelo backend;
- o worker cria a cobrança em `POST /v1/orders` com `processing_mode=automatic`;
- cartão de crédito ou débito pode retornar aprovado, recusado ou pendente; Pix normalmente retorna pendente e instruções de QR Code. Na Orders API, mapear `CREDIT_CARD` para `credit_card` e `DEBIT_CARD` para `debit_card`;
- persiste `externalOrderId`, IDs de transação e resposta allowlisted antes de concluir o receive;
- mantém o Payment em `PENDING` enquanto a tentativa estiver QUEUED/PROCESSING/PENDING_PROVIDER/RETRYABLE_ERROR;
- valida `x-signature` e `x-request-id`, extrai o ID notificado e consulta `GET /v1/orders/{id}`;
- confere `external_reference`, valor e moeda antes de aplicar a transição;
- trata notificações duplicadas e fora de ordem de forma idempotente;
- timeout ou resposta ambígua não vira `REJECTED` sem reconciliação;
- não implementa refund no MVP.

Uma recusa comercial encerra a PaymentAttempt. O Payment só muda para REJECTED quando não houver retry permitido ou a política de checkout decidir encerrar a cobrança; assim o mesmo Order pode receber outra tentativa sem recriar reserva ou Payment.

O retorno imediato da Orders API melhora a UX, mas o webhook mais consulta server-to-server é a reconciliação definitiva. A SQS desacopla latência/indisponibilidade do Mercado Pago da capacidade HTTP do storefront.

Order jamais importa SDK Mercado Pago.

## 8. Casos de uso

- `CreatePendingPayment`: idempotente por reference type/id.
- `QueuePaymentAttempt`: cria/reutiliza tentativa por `(paymentId, clientRequestId)`, cifra instrução efêmera e grava evento na Outbox.
- `ProcessQueuedPaymentAttempt`: consumer SQS que chama o provider e persiste resultado idempotente.
- `ReconcileMercadoPagoNotification`: valida a notificação e consulta o pagamento remoto.
- `CreateAndProcessCounterSalePayment`: síncrono apenas com Fake no MVP.
- `CancelPendingPayment`.
- `GetPaymentAdmin`, `ListPaymentsAdmin`.
- `RefundPayment`: contrato futuro, não endpoint ativo.

## 9. API pública interna

### `PaymentApi`

```text
createPending(referenceType, referenceId, amount, correlationId)
  -> PaymentCreatedView

queueAttempt(paymentId, clientRequestId, method, providerInput, correlationId)
  -> PaymentAttemptAcceptedView

createAndProcessCounterSale(referenceId, amount, correlationId)
  -> PaymentView (APPROVED, REJECTED ou PENDING para retry técnico)

cancelPending(paymentId, referenceId, correlationId)
  -> PaymentView
```

Repetição de create com mesma referência/amount retorna o Payment existente, inclusive se ele já estiver terminal, sem recriá-lo ou trocar seu provider. Valor diferente gera conflito; não altera amount silenciosamente. O provider é resolvido no servidor apenas para um Payment novo: CounterSale usa FAKE; checkout online usa FAKE até o adapter Mercado Pago e a validação da sua configuração estarem prontos. Quando essa integração estiver ativa, o resolver poderá selecionar Mercado Pago para novas referências sem alterar pagamentos antigos.

`createAndProcessCounterSale` bloqueia a referência, cria um Payment FAKE quando necessário e chama o Fake de forma síncrona com `paymentId` como chave idempotente. Aprovação ou recusa terminal é persistida e publica o evento na mesma transação. Replay terminal retorna o Payment existente sem chamar o provider. Erro técnico transitório mantém PENDING para que a próxima chamada use o mesmo `paymentId`; Sales só deve concluir/baixar estoque quando a view vier APPROVED. A futura operação Sales envolve Payment e estoque na mesma transação para rollback conjunto.

`queueAttempt` bloqueia o Payment da referência Order, cria uma tentativa `QUEUED` por `(paymentId, clientRequestId)` e grava `payment.attempt-requested v1` na Outbox na mesma transação. Para Mercado Pago, a instrução efêmera é cifrada antes da linha da Outbox; para Fake, não há instrução. O serviço apaga sua cópia em memória e a cópia do comando após a chamada; o módulo chamador deve apagar seu buffer original. Replay do mesmo ID/método retorna a tentativa existente sem nova mensagem, inclusive se o status mudou. ID repetido com outro método e uma segunda tentativa enquanto a primeira estiver ativa geram conflito. O evento usa `attemptId` como aggregateId e carrega apenas `attemptId`, `paymentId`, `provider`, `method` e `requestedAt`; nem token nem referência comercial entram no payload.

`PaymentAttemptAcceptedView` contém `paymentId`, `attemptId`, método, status atual e `statusUrl` do Order. Nunca contém Access Token nem dados brutos de cartão. O endpoint REST de Order e o worker da fila permanecem em suas respectivas tasks.

### `PaymentQueryApi`

Retorna status/amount/provider/reference para consumidores autorizados; sem repository/entity/failure payload sensível.

## 10. REST API

Pagamento é criado pelo checkout/venda, não por endpoint CUSTOMER genérico. O endpoint autenticado de tentativa pertence ao módulo Order, que valida ownership e delega para `PaymentApi` sem criar dependência Payment → Order.

### Customer via Order

| Método/URL | Resultado | Objetivo |
|---|---|---|
| `POST /api/v1/orders/{orderId}/payment-attempts` | `202 Accepted` | tokenizar/solicitar método e enfileirar tentativa idempotente |
| `GET /api/v1/orders/{orderId}` | `200` | polling do pedido, Payment e tentativa ativa; inclui instruções Pix allowlisted |

### Admin

| Método/URL | Permission | Objetivo |
|---|---|---|
| `GET /api/v1/admin/payments` | PAYMENT_READ | listar por status/provider/referenceType/referenceId/createdFrom/createdTo, com page e size |
| `GET /api/v1/admin/payments/{paymentId}` | PAYMENT_READ | detalhe operacional seguro |
| `POST /api/v1/payments/webhooks/mercado-pago` | assinatura Mercado Pago | validar notificação `order` e guardar ponteiro idempotente para reconciliação |

Sem `webhook-secret`, o endpoint responde `503` e não aceita notificações. Com o segredo configurado, requer `x-signature` HMAC-SHA256 e `x-request-id`, confere `data.id` e `type=order`, e persiste apenas request ID, order ID e timestamp da assinatura. Um worker reivindica registros da inbox com lease, consulta `GET /v1/orders/{id}` fora da transação, valida ID, `external_reference`, valor e país/moeda, e aplica a transição sob lock do Payment. `processed/accredited` aprova uma vez; `failed`/`expired` encerram a tentativa sem rejeitar automaticamente o Payment; `canceled` cancela a tentativa. Estados pendentes aguardam nova notificação e falhas de consulta recebem backoff. Estados fora do MVP, como refund e chargeback, não alteram Payment automaticamente. Não há refund endpoint no MVP. `OrderResponse` expõe somente status, attemptId, método, instruções Pix necessárias e expiração.

## 11. DTOs

- internos: `CreatePaymentCommand`, `PaymentCreatedView`, `QueuePaymentAttemptCommand`, `PaymentAttemptAcceptedView`, `ProviderPaymentCommand`, `ProviderResult`;
- REST: `PaymentAdminSummaryResponse`, `PaymentAdminResponse`, filtros;
- nenhum DTO aceita PAN, CVV, senha ou access token; o request de cartão aceita somente token Mercado Pago efêmero;
- amount de API interna vem de Order/Sales, nunca frontend direto.

## 12. Repositories

- `PaymentRepository`: by id/reference e lock pessimista da raiz para mutações do agregado; a busca administrativa usa Criteria JPA com filtros opcionais e paginação ordenada por createdAt/id decrescentes;
- `PaymentAttemptRepository`: by id/clientRequestId/externalOrderId, tentativa ativa e lock por id;
- unique Payment por referência e unique `(payment_id, client_request_id)`; múltiplas tentativas são permitidas;
- adapter JPA interno, com entidades separadas do domínio. A gravação do Payment e de suas tentativas ocorre na mesma transação pelo `PaymentRepository`; o repository de tentativa é apenas para consultas e locks.

`findByIdForUpdate`, `findByReferenceForUpdate` e `findByIdForUpdate` da tentativa exigem uma transação do chamador. A raiz Payment é bloqueada antes da tentativa; isso serializa as mudanças de estado e evita que duas tentativas ativas concorram. O `@Version` da raiz detecta snapshots antigos. A coluna `version` da tentativa acompanha a revisão do domínio sob o lock da raiz, inclusive quando há múltiplas transições antes de um único save. O adapter grava uma tentativa antiga como terminal e faz flush antes de inserir a próxima tentativa ativa, respeitando o índice parcial do banco. Para criação simultânea da mesma referência, `createPending` adquire um advisory lock transacional antes da consulta; a constraint `uk_payment_reference` é a garantia final do banco.

## 13. Transações, concorrência e idempotência

- create pending participa da transação do checkout;
- criação da tentativa e `payment.attempt-requested` entram na mesma transação da Outbox;
- o dispatcher publica somente após commit no SNS e a subscription entrega à SQS `payment-processing`;
- o consumer registra `(consumer_name,eventId)`, bloqueia Payment/Attempt e só processa estados compatíveis;
- mensagem SQS contém IDs e metadados mínimos; a instrução efêmera cifrada é carregada do banco;
- DeleteMessage ocorre somente depois do commit do resultado;
- provider Fake é idempotente por paymentId;
- update + evento resultado na mesma transação;
- duplicata de provider/event não republica transição já aplicada;
- o handler local valida `aggregateId`, provider e método contra o Payment persistido. Em transações curtas separadas, passa a tentativa para PROCESSING, chama Fake sem transação e grava o resultado. `PaymentApproved` só sai na primeira aprovação; recusa comercial encerra apenas a tentativa. Erro transitório grava `RETRYABLE_ERROR`, falha a entrega e permite redelivery com o mesmo `attemptId`; o ledger `(consumerName,eventId)` é gravado somente após sucesso. Mensagem Mercado Pago permanece em retry até seu adapter estar disponível;
- timeout externo não vira REJECTED sem reconciliação;
- falha transitória usa visibility/backoff e pode retornar a QUEUED; DLQ representa falha técnica, nunca rejeição comercial;
- CounterSale processa Fake local dentro de transação curta; Mercado Pago é exclusivo do checkout online e assíncrono via SQS.

## 14. Eventos

- `PaymentCreated v1`: publicado na transação de criação do aggregate; repetir a mesma referência não publica outro evento;
- `payment.attempt-requested v1`: comando assíncrono externalizado via Outbox/SNS/SQS para o worker Payment;
- `PaymentApproved v1`: publicado uma vez por transição terminal de aprovação, incluindo `externalPaymentId` quando há tentativa; Order reagirá quando `referenceType=ORDER`;
- `PaymentRejected v1`: publicado uma vez por rejeição terminal do Payment, com `reasonCode` allowlisted; rejeitar apenas uma tentativa não emite este evento; Order reagirá;
- `PaymentCancelled v1`: publicado uma vez por cancelamento terminal do Payment, com referência e correlação; Order poderá liberar a reserva quando consumir esse fato;
- `PaymentRefunded v1`: contrato futuro.

Payloads e retries em `architecture/EVENTS.md`. Eventos não carregam Order entity.
Os quatro fatos são eventos internos com `eventId`, `correlationId`, tipo e versão 1 explícitos. O publisher exige transação ativa e entrega ao Spring antes do commit para registro por listeners transacionais. O listener de Order e a persistência do Event Publication Registry permanecem na task de integração correspondente.

## 15. Segurança

- APIs internas não são controllers públicos;
- admin requer PAYMENT_READ;
- provider config não é controlada por CUSTOMER;
- responses/logs não expõem credenciais/provider raw payload;
- Public Key pode ser entregue ao frontend; Access Token e webhook secret são exclusivamente server-side;
- token efêmero não entra em EventEnvelope/SQS/log; storage temporário é cifrado e apagado após consumo/expiração;
- webhook não usa sessão CUSTOMER: exige assinatura válida do Mercado Pago;
- `access-token` e `webhook-secret` são server-side, vêm do ambiente e nunca entram em log/response;
- payload do webhook não é autoridade para status: o backend consulta a API e compara referência, valor e moeda;
- externalPaymentId não é segredo, mas não concede acesso;
- alteração manual de status não possui endpoint.

## 16. Exceptions

- `PaymentNotFoundException` → 404;
- `PaymentReferenceConflictException` → 409;
- `InvalidPaymentAmountException` → 400/409 interno;
- `PaymentAlreadyProcessedException` → resultado idempotente ou 409 se conflitante;
- `InvalidPaymentTransitionException` → 409;
- `UnsupportedPaymentProviderException` → 422/409;
- `PaymentProviderTemporaryException` → retry/reconciliação SQS, sem rejeitar Payment;
- `PaymentProviderPermanentException` → REJECTED somente quando semântica confirmar rejeição.

## 17. Migrations e testes

As migrations Flyway em `db/migration/payment` criam o schema `payment`, as tabelas `payment`, `payment_attempt` e `attempt_instruction`, constraints, checks, índices e colunas de versionamento. A referência de Order/CounterSale é um UUID externo sem FK entre módulos. A referência comercial é única, assim como `(payment_id, client_request_id)` e `external_order_id` quando presente. Um índice parcial permite somente uma tentativa ativa por Payment, inclusive sob concorrência.

`attempt_instruction` guarda apenas ciphertext de curta duração, nonce AES-GCM de 12 bytes, identificador não secreto da chave e expiração. O `AttemptInstructionStore` grava instruções somente para tentativas QUEUED de Payments Mercado Pago pendentes, no mesmo commit da tentativa já persistida, com no máximo 4096 bytes e 15 minutos de validade. O adapter JDBC usa AES-256-GCM com nonce aleatório e `attemptId` como dado autenticado; repetição com os mesmos bytes mantém a expiração original, enquanto bytes diferentes geram conflito. `read` nunca devolve dados vencidos e os apaga; uma limpeza agendada remove os demais vencidos a cada minuto. Após uso pelo futuro worker, ele deve chamar `delete`, sem colocar plaintext em eventos, SQS, Payment ou PaymentAttempt.

A chave é fornecida somente em runtime por `spacefit.payment.instruction.key-id` (identificador público) e `spacefit.payment.instruction.key-base64` (32 bytes em Base64, por exemplo via variáveis de ambiente `SPACEFIT_PAYMENT_INSTRUCTION_KEY_ID` e `SPACEFIT_PAYMENT_INSTRUCTION_KEY_BASE64`). Ausência de ambas mantém o Fake operacional, mas a gravação da instrução falha de forma explícita. Configuração parcial ou inválida falha na inicialização. A troca da chave ativa exige aguardar a expiração e limpeza das instruções antigas; suporte simultâneo a múltiplas chaves fica para a integração operacional.

Testes:

- state machine/amount BigDecimal;
- create idempotente e conflito de amount;
- Fake approve/reject determinístico via injeção;
- public request não escolhe outcome;
- tentativa gravada com Outbox na mesma transação;
- `202`, polling e nova tentativa por clientRequestId;
- consumer SQS duplicado, concorrente, timeout, retry, visibility e DLQ;
- provider transient retry;
- approved/rejected eventos uma vez;
- duplicata não confirma Order duas vezes (integração);
- admin permission;
- repository/controller/Modulith/Event Registry.
- adapter Mercado Pago com servidor HTTP simulado, assinatura inválida, replay, timeout e divergência de valor/referência.

## 18. Configuração e seleção automática do Mercado Pago

```properties
spacefit.payment.mercado-pago.access-token=${MERCADO_PAGO_ACCESS_TOKEN:}
spacefit.payment.mercado-pago.public-key=${MERCADO_PAGO_PUBLIC_KEY:}
spacefit.payment.mercado-pago.webhook-secret=${MERCADO_PAGO_WEBHOOK_SECRET:}
spacefit.payment.mercado-pago.notification-url=${MERCADO_PAGO_NOTIFICATION_URL:}
spacefit.messaging.aws.queue-urls=${SPACEFIT_MESSAGING_QUEUE_URLS:}
```

No profile AWS, `SPACEFIT_MESSAGING_QUEUE_URLS` inclui o output `PaymentProcessingQueueUrl` da stack de mensageria; o poller existente consome essa lista.

O backend expõe ao storefront somente disponibilidade do Mercado Pago e a Public Key, que é pública. Access Token e webhook secret nunca integram a configuração pública.

Sem configuração completa, nenhuma credencial é exigida para operar com FAKE; o checkout não oferece métodos Mercado Pago. O webhook só aceita notificações com segredo configurado e assinatura válida. O provider é resolvido no servidor, nunca pelo request do cliente. Quando todos os dados exigidos estiverem presentes e válidos, o checkout online usa Mercado Pago automaticamente. Configuração parcial mantém FAKE e informa quais campos faltam sem revelar valores; valores fornecidos mas inválidos não ativam a integração. O passo a passo operacional está em `docs/07-infrastructure/integrations/mercado-pago-checkout.md`.

## 19. Decisões/evoluções

- Payment usa referenceType/id para reutilizar Order/Sales sem dependência reversa.
- Fake local é async para Order e síncrono para POS; ambos usam mesma porta/regra.
- Uma Payment por referência e múltiplas PaymentAttempt explícitas.
- Checkout Transparente via Orders API faz parte do MVP; FAKE atende o checkout até a configuração do Mercado Pago ser informada e permanece disponível para desenvolvimento e testes.
- SQS faz parte do caminho de processamento externo; não participa da transação síncrona de reserva/criação do pedido.
- O frontend aceita consistência eventual e acompanha o resultado por polling; webhook/reconciliação podem vencer corrida com o worker sem regredir estado.
- Refund e os demais produtos Mercado Pago permanecem fora do MVP.
