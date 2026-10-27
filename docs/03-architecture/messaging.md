# Space Fit — Mensageria e Fluxos Orientados a Eventos

> **Classificação documental:** o [ADR-004](adr/ADR-004-durable-event-delivery-boundaries.md) e a [matriz PEND-TECH-010 decidida em 2026-09-29](event-publication-decisions.md) são CANONICAL para mecanismos e boundaries. Identity↔Customer passou a Registry para novos efeitos na Sprint 6; suas filas e handlers antigos persistem somente para drenagem/reconciliação legada. As topologias e diagramas de Reporting/Notification/registration abaixo descrevem desenho anterior ou IaC ainda versionada; onde os tratam como consumidores externos, estão **OBSOLETE/CONFLICTING** como alvo e não autorizam implantação nem dupla entrega. Fluxos antigos de Order, cancelamento ou pickup continuam sujeitos a [`conflicts.md`](../09-management/conflicts.md).

## 1. Objetivo e limite

O Space Fit usa eventos para desacoplar reações, mas continua sendo um monólito modular. Mensageria não divide a aplicação em microserviços.

Serviços AWS permitidos nesta arquitetura:

- AWS SNS;
- AWS SQS.

Nenhum outro serviço AWS é pressuposto ou autorizado por este documento.

## 2. Mecanismos e critérios

### 2.1 API Java síncrona

Usar quando:

- o chamador precisa da resposta para continuar;
- a regra precisa participar da mesma transação;
- falha deve ser devolvida imediatamente;
- publisher e consumer estão no mesmo monólito.

Exemplos: cotar carrinho, validar endereço, reservar estoque, consumir/liberar reserva.

### 2.2 Spring Modulith Events

Usar quando:

- o fato já foi persistido;
- reação ocorre dentro do monólito;
- não é necessário bloquear a resposta original;
- desacoplamento reduz dependência sem exigir broker externo.

Exemplo implementado: `PaymentApproved` aciona Order. Não foi encontrado listener ativo de `PaymentCreated` que acione Fake provider no HEAD atual.

Listeners críticos usam Event Publication Registry para registrar publicação na transação original e permitir resubmission de listeners incompletos.

### 2.3 SQS

Usar quando:

- trabalho eventual pode ser processado fora do request;
- retry durável e isolamento de carga são úteis;
- duplicidade pode ser tratada;
- falha do consumer não pode bloquear o produtor.

SQS ainda aparece na infraestrutura versionada de Identity ↔ Customer para mensagens históricas em trânsito, mas as três novas publicações internas usam Registry desde `MESSAGING-RELIABILITY-002`. `payment-processing` é um transporte externo distinto e permanece na outbox. Reporting e Notification são módulos internos; não usar SQS somente para comunicação com eles.

### 2.4 SNS + SQS

Usar apenas quando houver consumidores de negócio realmente externos aprovados. Nenhum Reporting/Notification implantado fora do monólito foi identificado. O diagrama abaixo é **OBSOLETE como alvo atual** e preserva o desenho anterior; não provisionar suas filas para comunicação interna.

```plantuml
@startuml
title Fan-out selecionado

component "Event Externalizer" as Producer
cloud "SNS\n{env}-spacefit-business-events-v1" as SNS
queue "reporting-v1" as RQ
queue "notification-v1" as NQ
component Reporting
component Notification

Producer --> SNS : EventEnvelope
SNS --> RQ : filter policy
SNS --> NQ : filter policy
RQ --> Reporting
NQ --> Notification
@enduml
```

Não criar uma queue por evento. Uma queue representa ownership/ritmo de um consumer; filter policy seleciona eventos relevantes.

## 3. Topologia AWS

### 3.1 Inventário do desenho anterior/IaC, não alvo aprovado para módulos internos

As filas de registration e Reporting descritas abaixo não implementam o boundary decidido; Notification nem possui queue no template atual. Somente o transporte de `payment.attempt-requested` preserva justificativa externa identificada. O quadro é histórico e **não** demonstra recursos provisionados.

| Recurso | Tipo | Responsabilidade |
|---|---|---|
| `{env}-spacefit-business-events-v1` | SNS Standard Topic | Fan-out de fatos estáveis pós-commit |
| `{env}-spacefit-customer-registration-v1` | SQS Standard Queue | Customer consome solicitações de cadastro |
| `{env}-spacefit-customer-registration-dlq-v1` | SQS DLQ | Isolar solicitações de cadastro não processáveis |
| `{env}-spacefit-identity-registration-v1` | SQS Standard Queue | Identity consome resultados do cadastro Customer |
| `{env}-spacefit-identity-registration-dlq-v1` | SQS DLQ | Isolar resultados de cadastro não processáveis |
| `{env}-spacefit-reporting-v1` | SQS Standard Queue | Atualizar projeções gerenciais |
| `{env}-spacefit-reporting-dlq-v1` | SQS DLQ | Isolar mensagens de reporting não processáveis |
| `{env}-spacefit-notification-v1` | SQS Standard Queue | Preparar WhatsApp e enviar e-mails operacionais da loja |
| `{env}-spacefit-notification-dlq-v1` | SQS DLQ | Isolar falhas de notification |
| `{env}-spacefit-payment-processing-v1` | SQS Standard Queue | Processar PaymentAttempt e chamar o Mercado Pago fora da request |
| `{env}-spacefit-payment-processing-dlq-v1` | SQS DLQ | Isolar falhas técnicas de processamento; nunca representar recusa comercial |

`{env}` é `dev`, `stg` ou `prod`. Nomes nunca misturam ambientes.

### 3.2 Recursos de Payment no template

```text
{env}-spacefit-payment-processing-v1
{env}-spacefit-payment-processing-dlq-v1
```

Essa fila faz parte do Checkout Transparente. A tentativa e a Outbox são persistidas antes da publicação; o worker chama a Orders API usando `attemptId` como idempotency key. `infra/aws/spacefit-messaging.yaml` define os recursos; aplique a stack e inclua o output `PaymentProcessingQueueUrl` em `SPACEFIT_MESSAGING_QUEUE_URLS` antes de ativar o processamento pelo profile `aws`. FakePaymentProvider pode continuar usando o mesmo handler por transporte local.

### 3.3 Standard versus FIFO

Decisão: Standard Queue.

- throughput suficiente e operação simples;
- entrega at-least-once é aceita;
- consumers já precisam ser idempotentes;
- ordenação global não é requisito.

Se ordem por aggregate virar requisito, avaliar FIFO com `MessageGroupId=aggregateId`, sem alterar antes de medir. Atualmente handlers usam event version/estado para não regredir projeções.

## 4. Configuração de SQS

| Propriedade | Filas ativas |
|---|---:|
| Visibility timeout inicial | 60s |
| Long polling | 20s |
| Batch receive | até 10 |
| Max receive count | 5 |
| Retention principal | 4 dias |
| Retention DLQ | 14 dias |
| Consumer concurrency inicial | 1 por instância |

Visibility timeout deve ser maior que o percentil alto de processamento. O consumer renova visibilidade apenas para operação legitimamente longa; loop/hang deve falhar e ir a retry.

### 4.1 Retry

Classificação:

- **transitório:** timeout PostgreSQL, conexão temporária; retry;
- **provider ambíguo:** timeout/5xx do Mercado Pago; consultar a Orders API pelo `attemptId` ou `externalOrderId`; não reenviar POST automaticamente;
- **concorrência:** retry com backoff se seguro;
- **permanente:** schema version desconhecida, payload inválido, referência incompatível; não repetir indefinidamente;
- **duplicata:** ACK como sucesso sem repetir efeito.

Backoff recomendado por alteração de visibility: aproximadamente 30s, 60s, 120s e 240s. Após `maxReceiveCount=5`, SQS move para DLQ.

Não fazer retry em loop dentro do mesmo receive por minutos. Isso mantém worker preso e mascara o receive count.

### 4.2 Dead Letter Queue

Toda queue ativa possui DLQ própria. Processo operacional:

1. alertar por métrica/log independente da plataforma de observabilidade;
2. inspecionar eventId, eventType, version e erro sem expor dado sensível;
3. corrigir código/dado/configuração;
4. testar replay em ambiente seguro;
5. redrive controlado para queue original;
6. confirmar idempotência/projeção;
7. nunca apagar lote sem registro de decisão.

DLQ não é arquivo morto nem substitui correção.

## 5. Configuração de SNS

### 5.1 Publicação

- topic Standard;
- body é o EventEnvelope JSON;
- message attributes: `eventType`, `version`, `correlationId`;
- raw message delivery habilitado nas subscriptions SQS;
- publisher nunca envia entidade JPA;
- publicação acontece apenas depois do commit de negócio.

### 5.2 Subscriptions do desenho anterior

Registration, Reporting e Notification nesta tabela estão **OBSOLETE como alvo de comunicação entre módulos** após PEND-TECH-010; a linha Payment continua aplicável ao transporte externo quando autorizado/configurado. Nenhuma alteração de infraestrutura ocorreu nesta decisão.

| Subscription | Eventos |
|---|---|
| Customer registration queue | `identity.customer-registration-requested` |
| Identity registration queue | `customer.registered`, `customer.registration-failed` |
| Reporting queue | OrderConfirmed, OrderCancelled, OrderDelivered, SaleCompleted, SaleUpdated, SaleDeleted, StockChanged, ProductCreated, ProductActivated, ProductDeactivated |
| Notification queue | OrderConfirmed, OrderReadyForPickup, OrderCancelled, OrderDelivered, SaleCompleted, StockChanged |
| Payment processing queue | `payment.attempt-requested` |

Filter policy usa o message attribute `eventType`. Alterar a lista exige atualizar [`events.md`](./events.md), testes de infraestrutura e configuração do ambiente.

### 5.3 Falha de publicação

O publisher usa a tabela transacional `messaging.outbound_message` como outbox:

1. a transação do aggregate persiste estado e envelope na outbox;
2. commit;
3. o dispatcher agendado tenta publicar no transporte configurado;
4. sucesso marca a mensagem como `PUBLISHED`;
5. falha marca `FAILED`, agenda nova tentativa e não registra payload em log.

Se SNS aceitar e a marcação de conclusão falhar, o evento pode ser publicado novamente. Consumers SQS usam `eventId` para idempotência.

## 6. Outbox transacional

O módulo `messaging` possui uma outbox própria porque o mesmo contrato atende o transporte local e a externalização SNS sem acoplar os módulos de negócio ao broker.

- estado de negócio e mensagem são gravados na mesma transação PostgreSQL;
- o dispatcher processa lotes limitados e respeita `next_attempt_at`;
- novos registros internos não dependem de SNS; somente mensagens legadas e boundaries externos usam esta outbox;
- o envelope precisa continuar desserializável durante a janela de retry;
- migrations das tabelas `outbound_message` e `processed_message` são controladas por Flyway;
- consumers registram `(consumer_name, event_id)` na mesma transação do efeito.

Não manter Event Publication Registry e esta outbox para a mesma publicação. Eventos internos de outros módulos podem continuar usando Spring Modulith, mas toda mensagem enviada a SNS passa pela outbox.

## 7. Idempotência de consumers

### 7.1 Algoritmo SQS

```text
receive message
  ↓
validar envelope/schema
  ↓
begin transaction
  ↓
INSERT processed_message(consumer,eventId)
  ├── conflito unique → commit/ACK (duplicata)
  └── inseriu
         ↓
     aplicar projeção/preparação
         ↓
       commit
         ↓
   DeleteMessage na SQS
```

Se `DeleteMessage` falhar depois do commit, a próxima entrega encontra a chave e confirma sem repetir efeito.

### 7.2 Efeito externo Mercado Pago

Para cada PaymentAttempt:

- persistir intenção antes de chamar provider;
- publicar somente `attemptId`/`paymentId` e metadados não sensíveis;
- carregar do banco a instrução efêmera cifrada;
- usar `attemptId` em `X-Idempotency-Key` e `external_reference`;
- reconciliar timeout ambíguo antes de reenviar;
- persistir resultado e IDs externos antes de `DeleteMessage`;
- nunca marcar `REJECTED` apenas porque request falhou;
- apagar token cifrado depois do consumo ou expiração.

Webhook pode chegar antes ou depois do worker. Ambos usam lock/versão e a mesma regra de reconciliação, sem regredir `APPROVED`/`REJECTED`. DLQ indica falha técnica e exige redrive controlado; não encerra Payment automaticamente.

## 8. Correlation e tracing lógico

- filtro HTTP aceita `X-Correlation-Id` apenas se UUID válido; senão gera UUID;
- response devolve o header;
- application services e eventos recebem o mesmo correlationId;
- SNS message attribute carrega correlationId;
- consumer repõe correlation no contexto de log;
- cada evento tem eventId próprio;
- retry preserva eventId e correlationId;
- novo fato decorrente recebe novo eventId, mas mantém correlationId.

Correlation ID não é credencial e não concede acesso.

## 9. Consistência eventual

Payment, Reporting e Notification podem atrasar alguns segundos. Suas APIs retornam `lastUpdatedAt` quando útil. O estado transacional de Order/Catalog/Payment continua oficial.

- Dashboard não confirma pedido nem altera estoque.
- Mensagem WhatsApp não é prova de pedido; Order no banco é fonte oficial.
- Falha de Reporting não reverte venda.
- Falha de Notification não reverte pedido.
- Rebuild de projeção usa eventos/reconciliação autorizada, não acesso informal a repositories alheios.

## 10. Perfis de execução

### `local`/Docker Compose — descrição anterior, não prova de handlers atuais

- SNS/SQS externalization desabilitada;
- Reporting/Notification ainda não têm handlers de negócio ativos comprovados; quando implementados no monólito, reações internas duráveis usam Registry;
- o handler de Payment pode usar transporte local após commit com provider Fake; testes do Mercado Pago usam servidor HTTP simulado;
- registry ainda pode ser testado;
- nenhuma credencial AWS é necessária;
- apenas API e PostgreSQL sobem.

### `aws` — configuração versionada anterior à migração

- externalizer SNS habilitado;
- consumers SQS habilitados;
- o consumer `payment-processing` é o único caminho ativo para chamar Mercado Pago;
- a desativação de listeners internos para usar SQS entre módulos contradiz PEND-TECH-010 e requer reconciliação antes de uso;
- handlers de application são os mesmos;
- startup falha de forma clara se configuração obrigatória estiver ausente.

Os profiles são mutuamente exclusivos para cada evento/consumer, prevenindo dupla projeção por configuração.

## 11. Fluxo de checkout

```plantuml
@startuml
title Checkout - criação, reserva e pagamento pendente

actor Customer
participant "Order API" as API
participant "CartCheckoutApi" as Cart
participant "CustomerQueryApi" as CustomerApi
participant "CatalogCheckoutApi" as Catalog
participant "Order Application" as OrderApp
participant "PaymentApi" as Payment
database PostgreSQL as DB

Customer -> API : POST /api/v1/checkout
API -> OrderApp : checkout(authenticatedCustomer, request)
OrderApp -> Cart : getCheckoutSnapshot(customerId, cartItemIds)
Cart --> OrderApp : cartId + version + selected cartItemId/variant/quantity
OrderApp -> CustomerApi : validate customer/address
CustomerApi --> OrderApp : customer + address snapshot
OrderApp -> Catalog : quoteForOrder(selectedItems)
Catalog --> OrderApp : official prices/costs/availability
OrderApp -> OrderApp : calculate subtotal/fee/total
OrderApp -> DB : begin transaction
OrderApp -> Catalog : reserve(reference=ORDER/orderId, selectedItems)
Catalog -> DB : lock Stock rows in sorted order\ninsert reservations + movements
Catalog --> OrderApp : reservationIds
OrderApp -> DB : insert Order + item/address snapshots
OrderApp -> Payment : createPending(ORDER, orderId, total)
Payment -> DB : insert Payment PENDING\npublish PaymentCreated
OrderApp -> Cart : convertSelection(customerId, cartId, version, orderId, cartItemIds)
Cart -> DB : flush original CONVERTED with selected items\ninsert successor ACTIVE with unselected items
OrderApp -> DB : commit
OrderApp --> API : Order PENDING_PAYMENT
API --> Customer : 201 Created + paymentId
@enduml
```

`cartItemIds` são apenas seletores. Variante, quantidade e preço vêm do Cart/Catalog; itens
desmarcados não são cotados ou reservados e permanecem no sucessor ACTIVE.

### 11.1 Tentativa assíncrona do Checkout Transparente

```plantuml
@startuml
title Checkout Transparente - tentativa assíncrona

actor Customer
participant Storefront
participant "Order API" as API
participant Payment
database PostgreSQL as DB
participant Outbox
cloud SNS
queue "payment-processing" as SQS
participant "Payment Worker" as Worker
participant "Mercado Pago Orders API" as MP

Customer -> Storefront : escolhe cartão ou Pix
Storefront -> Storefront : tokeniza cartão com MercadoPago.js
Storefront -> API : POST /orders/{id}/payment-attempts\nclientRequestId + token/método
API -> Payment : queueAttempt(paymentId, ...)
Payment -> DB : PaymentAttempt QUEUED\ninstrução efêmera cifrada
Payment -> Outbox : payment.attempt-requested
Payment -> DB : commit
API --> Storefront : 202 + attemptId + statusUrl
Outbox -> SNS : após commit
SNS -> SQS : filter payment.attempt-requested
SQS -> Worker : EventEnvelope sem token
Worker -> DB : lock; QUEUED -> PROCESSING\ncarrega instrução cifrada
Worker -> MP : POST /v1/orders\nX-Idempotency-Key=attemptId
MP --> Worker : approved/rejected/pending + IDs/QR
Worker -> DB : persiste resultado\nremove instrução efêmera
Worker -> SQS : DeleteMessage após commit
Storefront -> API : GET /orders/{id} (polling)
@enduml
```

O polling não confirma pagamento por conta própria; ele apenas apresenta o estado oficial persistido. O webhook do tópico `order` consulta `GET /v1/orders/{id}` e pode concluir a mesma tentativa de forma idempotente.

## 12. Fluxo de reserva de estoque

```plantuml
@startuml
title Reserva concorrente de estoque

participant "Order A" as A
participant "Order B" as B
participant "CatalogInventoryApi" as Inv
database "Stock row" as Stock

par Tentativa A
  A -> Inv : reserve(variant X, 1)
  Inv -> Stock : SELECT ... FOR UPDATE
  Stock --> Inv : quantity=1, reserved=0
  Inv -> Stock : reserved=1\nStockReservation RESERVED\nStockMovement RESERVATION
  Inv --> A : success
else Tentativa B
  B -> Inv : reserve(variant X, 1)
  Inv -> Stock : waits for row lock
  Stock --> Inv : quantity=1, reserved=1
  Inv --> B : InsufficientStock
end
@enduml
```

Somente uma transação confirma. A segunda retorna `409` e seu checkout reverte.

## 13. Pagamento aprovado

**OBSOLETE como contrato de Order:** o diagrama histórico abaixo conserva `PAID → CONFIRMED`, `OrderConfirmed` e pickup-code. O fluxo atual comprovado na Sprint 9 é PaymentApproved via Registry → Order `IN_PREPARATION`, consumo único da reserva e, por comandos autorizados, `SHIPPED → DELIVERED`. Eventos de envio/entrega têm `eventId/orderId/actorId/correlationId/occurredAt`, sem outbox/SQS interno. O teste integrado verifica listeners de teste duráveis no Registry, sem afirmar que Notification/Reporting produtivos existem. [Evidência](../../support/evidence/testing/task-order-alignment-005-2026-09-30.md) e [matriz canônica](event-publication-decisions.md).

```plantuml
@startuml
title Pagamento aprovado e confirmação

participant "Payment Worker/Webhook Reconciler" as Processor
participant Payment
database PostgreSQL as DB
participant "Spring Modulith Registry" as Registry
participant Order
participant Catalog
participant "SNS Externalizer" as Ext
cloud SNS

Processor -> Payment : process(paymentId)
Payment -> DB : PENDING -> APPROVED
Payment -> Registry : publish PaymentApproved
Payment -> DB : commit
Registry -> Order : PaymentApproved
Order -> DB : lock Order; validate idempotency
Order -> Catalog : consumeReservation(ORDER/orderId)
Catalog -> DB : lock Stock\nquantity -= reserved\nreserved -= reserved\nONLINE_SALE movement
Order -> DB : PAID -> CONFIRMED\ngenerate ticket/pickup code if needed
Order -> Registry : OrderConfirmed
Order -> DB : commit
Registry -> Ext : OrderConfirmed
Ext -> SNS : EventEnvelope v1
@enduml
```

Se o handler Order falhar, Payment continua APPROVED e a publicação incompleta é reenviada. A reserva permanece protegendo o saldo até confirmação.

## 14. Pagamento recusado

```plantuml
@startuml
title Pagamento recusado e liberação

participant Payment
participant "Spring Modulith Registry" as Registry
participant Order
participant Catalog
database PostgreSQL as DB

Payment -> DB : PENDING -> REJECTED
Payment -> Registry : PaymentRejected
Payment -> DB : commit
Registry -> Order : PaymentRejected
Order -> DB : lock Order
Order -> Catalog : releaseReservation(ORDER/orderId)
Catalog -> DB : reserved -= amount\nRESERVATION_RELEASE movement
Order -> DB : status -> CANCELLED
Order -> Registry : OrderCancelled
Order -> DB : commit
@enduml
```

Entrega duplicada não libera novamente: reservation já `RELEASED` retorna resultado idempotente.

## 15. Cancelamento

```plantuml
@startuml
title Cancelamento de pedido

actor Actor
participant "Order API" as API
participant Order
participant Catalog
participant Payment
database PostgreSQL as DB

Actor -> API : cancel(orderId, reason)
API -> Order : authorize own/admin + state transition
alt PENDING_PAYMENT com reserva
  Order -> Catalog : releaseReservation
  Order -> Payment : cancelPending
else CONFIRMED permitido pela política
  Order -> Catalog : returnConsumedStock\n(reference ORDER_CANCELLATION)
  Order -> Payment : request refund (futuro)
end
Order -> DB : status CANCELLED + audit
Order --> Actor : 200/204
@enduml
```

No primeiro MVP, cancelamento após pagamento aprovado pode ser limitado ao OWNER até refund estar implementado. Não fingir refund automático.

## 16. Retirada

**OBSOLETE / OUT OF MVP:** fluxo histórico de PickupCode, sem endpoint/consumer ativo. BR-032 e o fulfillment canônico prevalecem; o diagrama é preservado como histórico e não autoriza implementação.

```plantuml
@startuml
title Retirada com PickupCode

actor Customer
actor Owner
participant "Order API" as API
participant Order
participant "AuditApi" as Audit
database PostgreSQL as DB

Customer -> API : GET /orders/{id}/pickup-code
API -> Order : verify ownership + READY_FOR_PICKUP
Order -> DB : decrypt code for authorized response
API --> Customer : code (never logged)

Owner -> API : POST /admin/orders/{id}/pickup/validate {code}
API -> Order : authorize ORDER_UPDATE_STATUS
Order -> DB : lock order; check rate limit\ndecrypt + constant-time compare
alt correct and unused
  Order -> DB : mark usedAt + DELIVERED
  Order -> Audit : ORDER_PICKUP_COMPLETED
  API --> Owner : success
else wrong/locked/reused
  Order -> DB : increment attempts/lock if threshold
  API --> Owner : generic rejection
end
@enduml
```

Código não aparece em event, AuditLog, log técnico ou WhatsApp.

## 17. Venda no balcão

```plantuml
@startuml
title Venda presencial / POS

actor Owner
participant "Sales API" as API
participant Sales
participant "CatalogSalesApi" as Catalog
participant "PaymentApi" as Payment
database PostgreSQL as DB
participant "Event Registry" as Registry

Owner -> API : POST /api/v1/admin/sales
API -> Sales : createCounterSale(request, actor)
Sales -> Catalog : resolve by variantId/SKU/label/barcode\nquote official price/cost
Sales -> DB : begin transaction
Sales -> Payment : process Fake/manual payment
Payment --> Sales : approved
Sales -> Catalog : consumeCounterSale(items, saleId)\nlocks sorted Stock rows
Catalog -> DB : COUNTER_SALE movements
Sales -> DB : insert sale + item snapshots COMPLETED
Sales -> Registry : SaleCompleted
Sales -> DB : commit
Sales --> Owner : 201 SaleResponse
@enduml
```

Venda de balcão não usa Cart, Checkout, Order online nem PickupCode. A tela revisa os itens e chama Sales diretamente. Reutiliza preço/estoque/payment/reporting através de APIs/eventos; depois do commit, `SaleCompleted` também chega à fila Notification para envio do e-mail-recibo da loja.

Edição e exclusão são exclusivas de CounterSale. `PUT /api/v1/admin/sales/{id}` aplica delta de estoque e publica `SaleUpdated`; `DELETE` faz exclusão lógica, devolve estoque e publica `SaleDeleted`. Ambas exigem `expectedVersion`, motivo e auditoria. Nenhum desses fluxos pode receber ou alterar um `orderId` online.

## 18. Tratamento de falhas parciais

| Falha | Estado esperado | Recuperação |
|---|---|---|
| Estoque insuficiente no checkout | transação revertida, sem Order/Payment | `409`, cliente ajusta carrinho |
| Provider falha temporariamente | Payment PENDING, Attempt RETRYABLE_ERROR, reserva mantida | worker consulta Orders API com lease/backoff; não reenvia POST automaticamente |
| Mensagem Payment vai para DLQ | Payment PENDING, Order PENDING_PAYMENT | alarme, recuperação independente da SQS e redrive controlado; DLQ não equivale a recusa |
| Webhook chega antes da resposta do worker | estado remoto reconciliado primeiro | lock/versão impedem regressão quando worker concluir |
| Payment rejeita | Payment REJECTED, Order CANCELLED, reserva RELEASED | fluxo idempotente |
| Payment aprovado, handler Order falha | Payment APPROVED, Order ainda pendente, reserva mantida | registry reenvia PaymentApproved |
| SNS indisponível | transação de negócio confirmada, publication incompleta | resubmission externalizer |
| Reporting falha | venda/pedido válidos, dashboard atrasado | SQS retry/DLQ |
| Notification/e-mail falha | pedido/venda/estoque continuam válidos; comunicação pendente | SQS retry/DLQ, sem rollback do negócio |
| DeleteMessage falha após commit | mensagem reaparece | processed_message evita repetição |

## 19. Testes obrigatórios

- Event Publication Registry recupera listener que falhou.
- Externalizer não publica antes do commit.
- Rollback não externaliza evento.
- Mesma mensagem SQS duas vezes atualiza projeção uma vez.
- Mesma tentativa SQS duas vezes usa a mesma `X-Idempotency-Key` e não duplica cobrança.
- EventEnvelope/SQS de Payment não contém token, PAN, CVV ou CPF completo.
- Timeout ambíguo consulta a Orders API antes de nova chamada.
- Webhook e worker concorrentes não regridem estado terminal.
- Mensagem inválida chega à DLQ após política.
- Filter policy não entrega evento irrelevante.
- Correlation/eventId permanecem no retry.
- PaymentApproved duplicado confirma/consome uma vez.
- PaymentRejected libera uma vez.
- Duas reservas da última unidade: somente uma confirma.
- Reporting/Notification local e AWS executam os mesmos handlers, nunca simultaneamente no mesmo profile.
- OrderConfirmed e SaleCompleted duplicados não enviam dois recibos à loja.
- StockChanged só envia alerta no cruzamento para estoque baixo e rearma após reposição.
- Nenhum payload contém PickupCode, senha ou entidade JPA.

## Obrigações de notificação e Completion — PEND-TECH-008 DECIDED

[Decisão do owner](../09-management/decisions/owner-completion-lock-coordination-2026-10-27.md): efeitos obrigatórios de negócio concluídos e intenção durável recuperável bastam para Completion; envio externo é assíncrono e não condiciona commit. Registry interno/outbox externo preservados, um mecanismo primário por boundary. Mensageria responde por causal/correlation identity, dedup/idempotência, retry/restart, tentativas preservadas, estado observável, reconciliação e recuperação operacional. Falha externa não reverte negócio nem elimina obrigação. Publicação sem consumer/obrigação recuperável e sendEmail() síncrono isolado não satisfazem o predicado. Esta obrigação aprovada não afirma que os fluxos pós-venda já estejam implementados.
