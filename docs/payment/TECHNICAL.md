# Payment Module — Technical Documentation

## 1. Objetivo

O módulo `payment` isola estado e processamento de pagamento dos módulos Order e Sales. Consumidores conhecem `PaymentApi`; detalhes de Fake ou Mercado Pago ficam atrás de `PaymentProvider` interno.

## 2. Escopo e não escopo

### Incluído no MVP

- `Payment` e sua máquina de estados;
- provider `FAKE`;
- criação idempotente por referência;
- processamento async local para Order;
- processamento imediato confiável para CounterSale com Fake;
- eventos Created/Approved/Rejected;
- consulta administrativa.

### Preparado, não implementado

- `MercadoPagoPaymentProvider`;
- webhook, externalPaymentId real, refund e disputa;
- SQS payment-processing.

Payment não conhece OrderRepository, SalesRepository, estoque ou ticket.

## 3. Arquitetura

```text
com.spacefit.payment
├── PaymentApi
├── PaymentQueryApi
├── events
├── domain
│   └── payment
├── application
│   ├── create
│   ├── process
│   └── query
├── infrastructure
│   ├── persistence
│   └── provider
│       └── fake
└── api/admin
```

`PaymentProvider` é porta interna de application/infrastructure. Não colocar classes Mercado Pago no domínio.

## 4. Modelo de domínio

### Payment

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | aggregate |
| `referenceType` | PaymentReferenceType | sim | ORDER/COUNTER_SALE |
| `referenceId` | UUID | sim | ID externo |
| `provider` | PaymentProviderType | sim | FAKE no MVP |
| `status` | PaymentStatus | sim | state machine |
| `amount` | BigDecimal | sim | `>0`, BRL |
| `currency` | String | sim | BRL |
| `externalPaymentId` | String | não | unique quando presente |
| `failureCode` | String | não | allowlisted, sem payload sensível |
| `createdAt` | Instant | sim | UTC |
| `updatedAt` | Instant | sim | UTC |
| `version` | long | sim | optimistic/lock |

### Enums/value objects

- `PaymentProviderType`: FAKE, MERCADO_PAGO (reserved/inactive).
- `PaymentStatus`: PENDING, APPROVED, REJECTED, CANCELLED, REFUNDED.
- `PaymentReferenceType`: ORDER, COUNTER_SALE.
- `PaymentAmount`: BigDecimal/currency BRL, scale 2.
- `ProviderResult`: approved/rejected + external ID/failure code mínimo.

## 5. UML

```plantuml
@startuml
title Payment Module

enum PaymentStatus { PENDING; APPROVED; REJECTED; CANCELLED; REFUNDED }
enum PaymentProviderType { FAKE; MERCADO_PAGO }
enum PaymentReferenceType { ORDER; COUNTER_SALE }

class Payment <<Aggregate>> {
  id: UUID
  referenceType: PaymentReferenceType
  referenceId: UUID
  provider: PaymentProviderType
  status: PaymentStatus
  amount: BigDecimal
  currency: String
  externalPaymentId: String?
  failureCode: String?
  createdAt: Instant
  updatedAt: Instant
  version: long
  +approve(result)
  +reject(reason)
  +cancelPending()
  +refund(result)
}

interface PaymentProvider {
  +process(command): ProviderResult
  +cancel(command): ProviderResult
  +refund(command): ProviderResult
}

class FakePaymentProvider
class MercadoPagoPaymentProvider <<future>>

Payment --> PaymentStatus
Payment --> PaymentProviderType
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
```

REJECTED, CANCELLED e REFUNDED são terminais. Duplicata do mesmo resultado é no-op idempotente; resultado conflitante é `409`/alerta operacional.

### Regras de negócio consolidadas

1. Uma referência possui um Payment no MVP.
2. Amount/currency são imutáveis depois da criação.
3. Somente provider ativo processa.
4. Cliente não controla outcome.
5. Apenas PENDING pode aprovar, rejeitar ou cancelar.
6. Resultado repetido igual é idempotente; resultado diferente é conflito.
7. Evento de resultado só existe depois da transição persistida.

## 7. PaymentProvider

Contrato interno recebe:

- paymentId como idempotency key;
- amount/currency;
- referenceType/referenceId;
- correlationId;
- metadados mínimos, sem entity.

Retorna resultado tipado. Provider não atualiza Order/Stock.

### FakePaymentProvider

- implementação única ativa;
- decisão é server-side;
- modo padrão configurado (`ALWAYS_APPROVE` em local, por exemplo);
- testes injetam outcome determinístico sem campo público “approve=true”;
- gera `externalPaymentId` fake único/idempotente derivado do paymentId com prefixo técnico, sem usar como autorização;
- repetição de process(paymentId) retorna mesmo resultado;
- pode simular erro transitório em teste controlado;
- não chama rede.

Cliente não escolhe “aprovar” no request.

### MercadoPagoPaymentProvider futuro

Somente a interface/preparação conceitual. Implementação futura exigirá:

- client API e credenciais externas;
- idempotency key;
- webhook autenticado/validado;
- externalPaymentId unique;
- reconcilição de timeout;
- duplicatas/out-of-order;
- refund;
- signature validation;
- eventos versionados.

Order jamais importa SDK Mercado Pago.

## 8. Casos de uso

- `CreatePendingPayment`: idempotente por reference type/id.
- `ProcessPendingPayment`: listener de PaymentCreated para Order.
- `CreateAndProcessCounterSalePayment`: síncrono apenas com Fake no MVP.
- `CancelPendingPayment`.
- `GetPaymentAdmin`, `ListPaymentsAdmin`.
- `RefundPayment`: contrato futuro, não endpoint ativo.

## 9. API pública interna

### `PaymentApi`

```text
createPending(referenceType, referenceId, provider, amount, correlationId)
  -> PaymentCreatedView

createAndProcess(referenceType=COUNTER_SALE, referenceId, provider=FAKE, amount, correlationId)
  -> PaymentResultView

cancelPending(paymentId, referenceId)
  -> PaymentView
```

Repetição de create com mesma referência/provider/amount retorna Payment existente. Valor diferente gera conflito; não altera amount silenciosamente.

### `PaymentQueryApi`

Retorna status/amount/provider/reference para consumidores autorizados; sem repository/entity/failure payload sensível.

## 10. REST API

Pagamento é criado pelo checkout/venda, não por endpoint CUSTOMER genérico.

### Admin

| Método/URL | Permission | Objetivo |
|---|---|---|
| `GET /api/v1/admin/payments` | PAYMENT_READ | listar por status/provider/reference/data |
| `GET /api/v1/admin/payments/{paymentId}` | PAYMENT_READ | detalhe operacional seguro |

Não há webhook Mercado Pago nem refund endpoint no MVP. OrderResponse expõe status necessário ao próprio customer.

## 11. DTOs

- internos: `CreatePaymentCommand`, `PaymentCreatedView`, `PaymentResultView`, `ProviderPaymentCommand`, `ProviderResult`;
- REST: `PaymentAdminSummaryResponse`, `PaymentAdminResponse`, filtros;
- sem cartão/senha/token no Fake MVP;
- amount de API interna vem de Order/Sales, nunca frontend direto.

## 12. Repositories

- `PaymentRepository`: by id, reference, external ID, lock pending, admin specs;
- unique reference no MVP;
- adapter JPA interno.

## 13. Transações, concorrência e idempotência

- create pending participa da transação do checkout;
- PaymentCreated fica no Event Publication Registry e processa após commit;
- processor bloqueia Payment e só age em PENDING;
- provider Fake é idempotente por paymentId;
- update + evento resultado na mesma transação;
- duplicata de provider/event não republica transição já aplicada;
- timeout futuro não vira REJECTED sem reconciliação;
- CounterSale processa Fake local dentro de transação curta; provider externo futuro exigirá fluxo async próprio.

## 14. Eventos

- `PaymentCreated v1`: consumido pelo processor interno;
- `PaymentApproved v1`: Order reage quando referenceType ORDER;
- `PaymentRejected v1`: Order reage;
- `PaymentRefunded v1`: contrato futuro.

Payloads e retries em `architecture/EVENTS.md`. Eventos não carregam Order entity.

## 15. Segurança

- APIs internas não são controllers públicos;
- admin requer PAYMENT_READ;
- provider config não é controlada por CUSTOMER;
- responses/logs não expõem credenciais/provider raw payload;
- future webhook terá autenticação própria, não sessão CUSTOMER;
- externalPaymentId não é segredo, mas não concede acesso;
- alteração manual de status não possui endpoint.

## 16. Exceptions

- `PaymentNotFoundException` → 404;
- `PaymentReferenceConflictException` → 409;
- `InvalidPaymentAmountException` → 400/409 interno;
- `PaymentAlreadyProcessedException` → resultado idempotente ou 409 se conflitante;
- `InvalidPaymentTransitionException` → 409;
- `UnsupportedPaymentProviderException` → 422/409;
- `PaymentProviderTemporaryException` → retry registry;
- `PaymentProviderPermanentException` → REJECTED somente quando semântica confirmar rejeição.

## 17. Migrations e testes

Migration cria schema/payment table, unique reference/external ID, checks/indexes/version.

Testes:

- state machine/amount BigDecimal;
- create idempotente e conflito de amount;
- Fake approve/reject determinístico via injeção;
- public request não escolhe outcome;
- PaymentCreated processado pós-commit;
- provider transient retry;
- approved/rejected eventos uma vez;
- duplicata não confirma Order duas vezes (integração);
- admin permission;
- repository/controller/Modulith/Event Registry.

## 18. Decisões/evoluções

- Payment usa referenceType/id para reutilizar Order/Sales sem dependência reversa.
- Fake local é async para Order e síncrono para POS; ambos usam mesma porta/regra.
- Uma Payment por referência no MVP; múltiplas tentativas exigirão modelagem futura explícita.
- Mercado Pago/SQS/refund/webhook não são implementados agora.
