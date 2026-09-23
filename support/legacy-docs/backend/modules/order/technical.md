# Order Module — Technical Documentation

> **Classificação documental:** LEGACY / CONFLICTING. Este documento preserva o modelo anterior de Order, ticket e PickupCode. A baseline aprovada está em FR-001/FR-002, BR-001–007/032, ADR-001 e `docs/09-management/conflicts.md`.

## 1. Objetivo

O módulo `order` orquestra o checkout online e mantém a fonte de verdade do pedido: itens históricos, valores, fulfillment, status, ticket e retirada. Ele coordena APIs públicas de Customer, Cart, Catalog e Payment sem acessar seus repositories.

## 2. Escopo e não escopo

### Incluído

- checkout do carrinho autenticado;
- `Order`, `OrderItem`, `OrderTicket`, `PickupCode`;
- snapshot de produto, preço, custo e endereço;
- número público amigável;
- máquina de estados;
- retirada/entrega e validação do código;
- reação idempotente a pagamento aprovado/rejeitado;
- REST próprio e administrativo.

### Não incluído

- venda balcão (Sales);
- cálculo logístico/transportadora/rastreamento real;
- cupom/motor de promoção no MVP;
- provider de pagamento;
- envio oficial de WhatsApp;
- PDF/impressão do ticket;
- cancelamento pós-pagamento/refund completo no primeiro incremento.

## 3. Arquitetura e dependências

```text
com.spacefit.order
├── OrderQueryApi
├── events
├── domain
│   ├── order
│   ├── fulfillment
│   ├── ticket
│   └── pickup
├── application
│   ├── checkout
│   ├── paymentreaction
│   ├── fulfillment
│   └── query
├── infrastructure
│   ├── persistence
│   ├── numbering
│   └── crypto
└── api
    ├── customer
    └── admin
```

Dependências permitidas: CustomerQueryApi, CartCheckoutApi, CatalogQuery/InventoryApi, PaymentApi e shared. Order consome a named interface de eventos Payment; Payment não depende de Order.

## 4. Modelo de domínio

### 4.1 Order

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | aggregate ID |
| `orderNumber` | OrderNumber/String | sim | público, único, `SF-00000128` |
| `customerId` | UUID | sim | ID externo |
| `paymentId` | UUID | sim após checkout | ID externo único |
| `status` | OrderStatus | sim | máquina de estados |
| `fulfillmentType` | FulfillmentType | sim | PICKUP/DELIVERY |
| `subtotal` | BigDecimal | sim | soma de itens |
| `discount` | BigDecimal | sim | zero no MVP, nunca negativo |
| `deliveryFee` | BigDecimal | sim | zero pickup; policy server-side delivery |
| `total` | BigDecimal | sim | subtotal-discount+fee |
| `paymentStatus` | OrderPaymentStatus | sim | projeção do Payment |
| `costTotalSnapshot` | BigDecimal | sim | custo histórico total |
| `createdAt` | Instant | sim | UTC |
| `updatedAt` | Instant | sim | UTC |
| `completedAt` | Instant | não | entregue |
| `version` | long | sim | optimistic/lock |

### 4.2 OrderItem

Snapshot imutável após criação:

| Atributo | Tipo | Regra |
|---|---|---|
| `id` | UUID | PK |
| `productVariantId` | UUID | ID externo histórico |
| `productName` | String | snapshot |
| `variantDescription` | String | exemplo `Preto / M` |
| `sku` | String | snapshot |
| `quantity` | int | positivo |
| `unitPrice` | BigDecimal | preço oficial no checkout |
| `totalPrice` | BigDecimal | unitPrice × quantity |
| `unitCostSnapshot` | BigDecimal | custo oficial histórico |

Alterar Product/Variant depois não muda o item.

### 4.3 DeliveryAddressSnapshot

Para DELIVERY, Order persiste recipientName, postalCode, street, number, complement, neighborhood, city, state e country. Não referencia Address após checkout.

### 4.4 OrderTicket

| Atributo | Tipo | Regra |
|---|---|---|
| `id` | UUID | PK |
| `orderId` | UUID | único/FK interna |
| `version` | int | versão do formato lógico |
| `issuedAt` | Instant | após confirmação |

O conteúdo é projetado a partir dos snapshots imutáveis do Order. Não armazenar PDF/binário. Se o layout do ticket precisar ser congelado no futuro, persistir render model versionado, não HTML arbitrário.

### 4.5 PickupCode

| Atributo | Tipo | Regra |
|---|---|---|
| `id` | UUID | PK |
| `orderId` | UUID | único/FK interna |
| `ciphertext` | bytes/base64 | AES-GCM, nunca logado |
| `iv` | bytes/base64 | aleatório e único por encryption |
| `failedAttempts` | int | não negativo |
| `lockedUntil` | Instant? | rate limit |
| `usedAt` | Instant? | invalida após sucesso |
| `createdAt` | Instant | UTC |

É gerado por `SecureRandom` com exatamente 4 dígitos e não precisa ser globalmente único.

### 4.6 Enums e value objects

- `OrderStatus`: PENDING_PAYMENT, PAID, CONFIRMED, PREPARING, READY_FOR_PICKUP, OUT_FOR_DELIVERY, DELIVERED, CANCELLED.
- `OrderPaymentStatus`: PENDING, APPROVED, REJECTED, CANCELLED, REFUNDED.
- `FulfillmentType`: PICKUP, DELIVERY.
- `OrderNumber`: formato/valor público.
- `Money` local ao contexto, currency BRL e scale/rounding definidos.
- `CancellationReason`: allowlist, sem texto livre como única informação.
- `OrderItemSnapshot`, `AddressSnapshot`.

## 5. Relacionamentos

```text
Customer 1 ---- 0..* Order            [ID externo]
Order 1 ---- 1..* OrderItem
Order 1 ---- 0..1 DeliveryAddressSnapshot
Order 1 ---- 0..1 PickupCode
Order 1 ---- 0..1 OrderTicket
Order 1 ---- 1 Payment                [ID externo]
```

Delivery exige address snapshot e não possui PickupCode. Pickup possui PickupCode após confirmação e não exige address.

## 6. UML

```plantuml
@startuml
title Order Module

enum OrderStatus {
  PENDING_PAYMENT
  PAID
  CONFIRMED
  PREPARING
  READY_FOR_PICKUP
  OUT_FOR_DELIVERY
  DELIVERED
  CANCELLED
}

enum FulfillmentType {
  PICKUP
  DELIVERY
}

class Order <<Aggregate>> {
  id: UUID
  orderNumber: String
  customerId: UUID
  paymentId: UUID
  status: OrderStatus
  fulfillmentType: FulfillmentType
  subtotal: BigDecimal
  discount: BigDecimal
  deliveryFee: BigDecimal
  total: BigDecimal
  paymentStatus: String
  costTotalSnapshot: BigDecimal
  createdAt: Instant
  updatedAt: Instant
  completedAt: Instant?
  version: long
  +markPaid(paymentId)
  +confirm()
  +startPreparation()
  +markReadyForPickup()
  +markOutForDelivery()
  +deliver()
  +cancel(reason)
}

class OrderItem <<Snapshot>> {
  productVariantId: UUID
  productName: String
  variantDescription: String
  sku: String
  quantity: int
  unitPrice: BigDecimal
  totalPrice: BigDecimal
  unitCostSnapshot: BigDecimal
}

class DeliveryAddressSnapshot <<Snapshot>>
class OrderTicket { id: UUID; version: int; issuedAt: Instant }
class PickupCode { id: UUID; ciphertext; iv; failedAttempts: int; lockedUntil: Instant?; usedAt: Instant? }

Order "1" *-- "1..*" OrderItem
Order "1" *-- "0..1" DeliveryAddressSnapshot
Order "1" *-- "0..1" OrderTicket
Order "1" *-- "0..1" PickupCode
Order --> OrderStatus
Order --> FulfillmentType
@enduml
```

## 7. Máquina de estados

```plantuml
@startuml
title Order State Machine

[*] --> PENDING_PAYMENT
PENDING_PAYMENT --> PAID : PaymentApproved
PENDING_PAYMENT --> CANCELLED : PaymentRejected / cancel pending
PAID --> CONFIRMED : stock reservation consumed
CONFIRMED --> PREPARING : owner starts
PREPARING --> READY_FOR_PICKUP : PICKUP
PREPARING --> OUT_FOR_DELIVERY : DELIVERY
READY_FOR_PICKUP --> DELIVERED : PickupCode validated
OUT_FOR_DELIVERY --> DELIVERED : owner confirms delivery
DELIVERED --> [*]
CANCELLED --> [*]
@enduml
```

Transições inválidas, como DELIVERED → PREPARING, sempre retornam `409`.

`PAID` e `CONFIRMED` podem ocorrer na mesma transação do handler PaymentApproved, mas ambas as invariantes são executadas: só confirma depois de consumir a reserva.

### Regras de negócio consolidadas

1. Order possui ao menos um item e valores não negativos.
2. `total = subtotal - discount + deliveryFee` com BigDecimal.
3. Preço/custo/endereço são snapshots oficiais do backend.
4. Cada cart é convertido no máximo uma vez.
5. Cada Order possui uma reserva e um Payment compatíveis.
6. Confirmação exige Payment aprovado e reservation consumida.
7. Rejeição/cancelamento pendente libera reservation.
8. Fulfillment determina as únicas transições logísticas possíveis.
9. Pedido DELIVERED/CANCELLED é terminal.
10. Toda reação duplicada mantém o mesmo estado sem repetir estoque/ticket/evento.

### Cancelamento MVP

- PaymentRejected: PENDING_PAYMENT → CANCELLED e release.
- OWNER pode cancelar PENDING_PAYMENT, cancelando payment pending e liberando reserva.
- Customer cancel próprio não é habilitado no primeiro MVP.
- CONFIRMED ou posterior exige refund/reversão formal; até o fluxo Fake refund ser entregue, retornar `409 REFUND_REQUIRED_NOT_SUPPORTED`.
- Nunca mudar para CANCELLED e esquecer estoque/pagamento.

## 8. Checkout

### Request confiável

```json
{
  "cartVersion": 4,
  "cartItemIds": [
    "9587893d-d4a9-4058-905e-01daf558879a",
    "0d94e510-1428-45f0-b06c-86c09d930343"
  ],
  "fulfillmentType": "DELIVERY",
  "addressId": "2fbb06a2-1eaa-49de-8744-51ce9ae9685c"
}
```

`cartItemIds` são somente seletores de linhas já existentes no carrinho ativo. A seleção é
transitória no frontend; o backend carrega `productVariantId` e `quantity` do CartSnapshot.
O request nunca aceita `customerId`, `productVariantId`, `quantity`, `unitPrice`, `cost`,
`subtotal`, `discount`, `deliveryFee`, `total`, `orderStatus`, `paymentStatus` ou `availability`.

### Sequência transacional

1. resolver userId/customerId da sessão;
2. validar `cartItemIds` não vazios e `cartVersion`;
3. obter CartSnapshot somente da seleção;
4. validar Customer ativo;
5. para DELIVERY, validar Address ownership e copiar snapshot;
6. consultar preço, custo e disponibilidade no Catalog em batch somente para os itens selecionados;
7. gerar orderId/orderNumber;
8. reservar estoque somente para os itens selecionados, em ordem determinística;
9. criar OrderItems somente com os itens selecionados;
10. calcular subtotal, entrega e total exclusivamente no backend;
11. criar Order PENDING_PAYMENT;
12. criar Payment PENDING;
13. chamar `convertSelection` no Cart com customerId, cartId, cartVersion, orderId e `cartItemIds`;
14. o Cart converte o original e preserva os itens restantes em um sucessor ACTIVE;
15. commit;
16. retornar Order criada;
17. qualquer falha reverte Order, Payment, reserva e divisão/conversão do carrinho.

Item desmarcado não é cotado, reservado nem transformado em OrderItem, mas também não é
removido definitivamente. Item selecionado indisponível faz o checkout inteiro falhar
atomicamente. Nenhum `cartItemId` é ignorado silenciosamente. Alteração concorrente do Cart
retorna `409 CART_CONCURRENTLY_UPDATED` e força novo GET antes de tentar novamente.

Order usa `CartCheckoutApi`/CartSnapshot, nunca CartRepository, e usa `CatalogInventoryApi`,
nunca StockRepository. Preço e quantidade não vêm do request. `CartCheckoutApi` participa
da mesma transação local do checkout; o processamento externo do pagamento permanece fora
da transação longa e só começa após o commit.

O núcleo implementado em `OrderCheckoutApi` recebe um `requestId` para replay idempotente,
valida a seleção e a cotação oficiais, reserva por `orderId`, cria `Payment PENDING` com
`PaymentReferenceType.ORDER` e o total calculado no servidor, persiste snapshots do pedido
e converte a seleção do carrinho no mesmo commit. Uma falha em qualquer etapa reverte Order,
Payment e reserva. O número do pedido vem de sequência PostgreSQL; a taxa fixa de entrega
usa `spacefit.order.delivery-fee` (padrão `0.00`). A superfície HTTP, eventos de resultado
e demais transições do ciclo de vida de Order seguem como tarefas próprias do módulo.

### Tentativa de pagamento assíncrona

Depois do `201` do checkout, o storefront envia:

```http
POST /api/v1/orders/{orderId}/payment-attempts
```

```json
{
  "clientRequestId": "0af98c60-17ef-4a52-b1f0-25a2f6af7027",
  "method": "CREDIT_CARD",
  "cardToken": "token-efemero",
  "paymentMethodId": "master",
  "installments": 3,
  "payer": {
    "email": "cliente@example.com"
  }
}
```

Para Pix, `method=PIX` contém apenas `clientRequestId` e `payer.email`. Para Fake,
`method=FAKE` contém apenas `clientRequestId`. `DEBIT_CARD` usa os mesmos campos de
cartão. Order rejeita campos extras, valida ownership, estado `PENDING_PAYMENT` e
compatibilidade do paymentId; Payment valida o método, persiste PaymentAttempt/Outbox e retorna:

```http
HTTP/1.1 202 Accepted
```

```json
{
  "orderId": "...",
  "paymentId": "...",
  "attemptId": "...",
  "status": "QUEUED",
  "statusUrl": "/api/v1/orders/{orderId}"
}
```

Repetir o request com o mesmo `clientRequestId` retorna a mesma tentativa. Um novo retry comercial usa novo `clientRequestId` e, para cartão, novo token. O endpoint não aceita amount, currency, status ou outcome.

### Consulta pelo storefront

`GET /api/v1/orders/{orderId}` inclui uma projeção mínima do pagamento: `paymentId`, status do Payment, tentativa ativa, método, status da tentativa, `lastUpdatedAt`, expiração e, para Pix pendente, QR Code/copia-e-cola allowlisted. Nunca inclui token, IDs internos desnecessários ou payload bruto do provider.

As rotas usam `ORDER_CREATE` para POST e `ORDER_READ_OWN` para GET, customerId da
sessão, busca por `orderId` e `customerId` e `Cache-Control: no-store`. O GET é
somente leitura e não processa tentativa nem infere aprovação a partir do QR.

O storefront faz polling enquanto a tentativa estiver `QUEUED`, `PROCESSING`, `RETRYABLE_ERROR` ou `PENDING_PROVIDER`. `APPROVED` conduz à confirmação; `REJECTED` permite nova tentativa conforme a política. Falha técnica/DLQ não cancela a Order automaticamente.

### Delivery fee

- PICKUP: zero.
- DELIVERY: política server-side simples/configurada no MVP (valor fixo BigDecimal), até existir módulo de frete.
- frontend nunca define fee.
- política e valor usados ficam snapshot no Order.

## 9. Reações de pagamento

### PaymentApproved

Handler transacional/idempotente implementado nesta etapa:

1. localizar Order por referenceId e lock;
2. validar paymentId/amount/status;
3. se já CONFIRMED/posterior, concluir sem repetir;
4. Catalog `consumeReservation(ORDER,orderId)`;
5. PENDING_PAYMENT → PAID com `paymentStatus=APPROVED` no mesmo commit;
6. conclusão do listener marca a publicação como completa.

`PAID → CONFIRMED`, criação de OrderTicket/PickupCode e OrderConfirmed ficam para a
etapa de confirmação. Assim o pedido não anuncia confirmação antes de possuir os
artefatos exigidos pelo fulfillment.

### PaymentRejected

Se PENDING_PAYMENT: liberar reserva idempotente, marcar paymentStatus REJECTED e
status CANCELLED na mesma transação. Duplicata não libera duas vezes. A publicação
de OrderCancelled para consumidores externos permanece na etapa de eventos Order.

Uma tentativa individual rejeitada só produz `PaymentRejected` quando a política encerrar o Payment. Se retries comerciais forem permitidos, a Order permanece `PENDING_PAYMENT` e o storefront pode criar nova tentativa antes da expiração da reserva.

### Amount mismatch

PaymentApproved com amount diferente do Order é falha de integridade `PAYMENT_AMOUNT_MISMATCH`; não confirma, mantém publicação incompleta/alerta e exige investigação.

Os listeners `@ApplicationModuleListener` recebem os eventos após o commit de Payment.
O Event Publication Registry JDBC persiste cada entrega com o evento de origem;
falhas ficam incompletas para replay no reinício. Order bloqueia a linha antes de
verificar status, ID de Payment e valor; o Catalog e a atualização de Order usam a
mesma transação local. O `actorId` técnico de Catalog é um UUID estável do consumidor
de eventos Order.

## 10. Fulfillment

### PICKUP

- código gerado na confirmação;
- customer próprio visualiza em endpoint `no-store`;
- validação só em READY_FOR_PICKUP;
- 5 falhas bloqueiam 15 minutos;
- acerto marca usedAt e DELIVERED na mesma transação;
- código reutilizado/Order entregue é rejeitado;
- conclusão manual é endpoint separado, motivo/audit obrigatório.

### DELIVERY

- snapshot obrigatório;
- OWNER: CONFIRMED → PREPARING → OUT_FOR_DELIVERY → DELIVERED;
- não há transportadora/rastreamento no MVP;
- confirmação administrativa gera AuditLog/evento.

## 11. OrderTicket

Resposta conceitual:

```text
SPACE FIT
Pedido #SF-00000128
Cliente: Maria
Data: 01/09/2026

1x Camiseta Oversized
Preto / M
R$ 89,90

Subtotal: R$ 89,90
Entrega: R$ 0,00
TOTAL: R$ 89,90
Forma: RETIRADA
Status: CONFIRMADO
```

- dados vêm de snapshots;
- locale `pt-BR`, timezone de exibição `America/Sao_Paulo`;
- customer próprio/OWNER podem consultar;
- PickupCode não integra o ticket administrativo compartilhável; endpoint próprio protege o código;
- PDF/impressão são futuras.

## 12. API pública interna

`OrderQueryApi` só existe para consumidor real e retorna `OrderPublicView` mínimo. Notification recebe OrderConfirmed payload e não acessa OrderRepository. Reporting usa eventos.

## 13. REST API

### CUSTOMER

| Método/URL | Objetivo | Códigos |
|---|---|---|
| `POST /api/v1/checkout` | criar pedido/reserva/payment pending | `201`, `400`, `401`, `409` |
| `GET /api/v1/orders` | listar pedidos próprios | `200` |
| `GET /api/v1/orders/{orderId}` | detalhe próprio | `200`, `404` |
| `GET /api/v1/orders/{orderId}/ticket` | ticket próprio confirmado | `200`, `404`, `409` |
| `GET /api/v1/orders/{orderId}/pickup-code` | código próprio PICKUP | `200`, `404`, `409`; `Cache-Control: no-store` |

### OWNER/admin

| Método/URL | Permission | Objetivo |
|---|---|---|
| `GET /api/v1/admin/orders` | ORDER_READ_ALL | listar/filtrar |
| `GET /api/v1/admin/orders/{orderId}` | ORDER_READ_ALL | detalhe sem PickupCode plaintext |
| `GET /api/v1/admin/orders/{orderId}/ticket` | ORDER_READ_ALL | ticket |
| `POST /api/v1/admin/orders/{orderId}/preparation` | ORDER_UPDATE_STATUS | iniciar preparação |
| `POST /api/v1/admin/orders/{orderId}/ready-for-pickup` | ORDER_UPDATE_STATUS | marcar pronto |
| `POST /api/v1/admin/orders/{orderId}/out-for-delivery` | ORDER_UPDATE_STATUS | saiu para entrega |
| `POST /api/v1/admin/orders/{orderId}/delivery/complete` | ORDER_UPDATE_STATUS | concluir entrega DELIVERY |
| `POST /api/v1/admin/orders/{orderId}/pickup/validate` | ORDER_PICKUP_VALIDATE | validar código e entregar |
| `POST /api/v1/admin/orders/{orderId}/cancel` | ORDER_CANCEL | cancelar estado permitido |
| `POST /api/v1/admin/orders/{orderId}/manual-completion` | ORDER_MANUAL_COMPLETE | exceção auditada |

Endpoints de transição são comandos explícitos; não existe PATCH genérico de status.

## 14. DTOs

- `CheckoutRequest`: cartVersion, cartItemIds, fulfillmentType, addressId?. Payment resolve o provider no servidor: FAKE até a configuração Mercado Pago estar completa e válida.
- `OrderResponse`, `OrderSummaryResponse`, `OrderItemResponse`.
- `OrderTicketResponse`.
- `PickupCodeResponse` somente customer próprio.
- `ValidatePickupCodeRequest`: code string de 4 dígitos; body mascarado em logs.
- `CancelOrderRequest`: reasonCode, note opcional allowlisted/limitada.
- `ManualCompleteOrderRequest`: reason obrigatório.
- requests nunca aceitam price/cost/status/customerId/paymentStatus.

## 15. Repositories

- `OrderRepository`: by id/customer, by number, lock by id, admin specs;
- `OrderTicketRepository`, `PickupCodeRepository` internos ou parte do aggregate;
- sequence adapter para OrderNumber;
- repositories não são públicos.

## 16. Transações e concorrência

- checkout é uma transação única no banco compartilhado;
- Catalog adquire locks de Stock em UUID order;
- Payment event handler bloqueia Order e reservation;
- status transition usa lock/version;
- Pickup validation bloqueia row antes de attempts/used;
- OrderNumber via sequence;
- event handler pode repetir depois de crash; estado/reservation asseguram idempotência;
- não chamar API de rede dentro do lock; Fake é local e processa pós-commit.

## 17. Segurança

- ORDER_CREATE/READ_OWN e query `id+customerId`;
- outro Customer recebe 404;
- admin por permissions específicas;
- PickupCode criptografado, no-store, sem logs/eventos/WhatsApp;
- manual completion e cancel geram AuditLog;
- unitCostSnapshot nunca aparece em response CUSTOMER;
- order list admin minimiza PII;
- backend calcula todos os valores.

## 18. Eventos

Publica: OrderCreated interno; OrderConfirmed/Cancelled/ReadyForPickup/Delivered conforme catálogo. Consome PaymentApproved/Rejected/Refunded. Envelope, payload e externalização em `architecture/EVENTS.md`.

## 19. Exceptions

- `OrderNotFoundException` → 404;
- `InvalidOrderTransitionException` → 409;
- `CheckoutCartChangedException` → 409;
- `CheckoutStockUnavailableException` → 409;
- `InvalidDeliveryAddressException` → 400/404;
- `PaymentAmountMismatchException` → 409/erro operacional;
- `PickupCodeInvalidException` → 409 genérico;
- `PickupCodeLockedException` → 429 ou 409 com retryAfter consistente;
- `PickupCodeAlreadyUsedException` → 409;
- `RefundRequiredNotSupportedException` → 409;
- `OrderConcurrentUpdateException` → 409.

## 20. Migrations

Criar schema `orders`, sequence, customer_order, items, address snapshot, ticket e pickup_code com constraints/índices de DATABASE.md. Não persistir PickupCode plaintext.

## 21. Testes

- cálculo BigDecimal/snapshots/number;
- todas transições válidas e inválidas;
- checkout ignora/rejeita preço frontend;
- seleção vazia/duplicada/inexistente/alheia e cart version conflict;
- checkout parcial cota, reserva e cria OrderItems somente para selecionados;
- itens desmarcados permanecem no sucessor ACTIVE;
- rollback inclui reserva, Order, Payment e divisão/conversão do Cart;
- mass assignment de item/quantidade/preço/status é rejeitado;
- Customer/address inactive/ownership;
- duas compras na última unidade: uma;
- approved consome reservation/confirma/ticket;
- rejected libera/cancela;
- PaymentApproved duplicado não repete;
- amount mismatch não confirma;
- Order de outro Customer bloqueado;
- PickupCode aleatório, encrypted, wrong/correct/reused/lock;
- WhatsApp/event/log sem código;
- owner transitions/audit/manual completion;
- repository/controller/integration/Modulith/registry recovery.

## 22. Decisões/evoluções

- Order representa somente online; CounterSale é aggregate Sales separado.
- Checkout síncrono até Payment pending; processamento pós-commit.
- Endereço e itens são snapshots.
- Cancelamento pós-aprovação aguarda refund formal; não simular.
- Futuro: frete, coupon, refund, expiração de pending/reservation, PDF, rastreamento e histórico de status, sem quebrar invariantes atuais.
