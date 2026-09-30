# Space Fit — Catálogo de Eventos

> **Classificação documental:** CANONICAL para convenções e contratos implementados; a [matriz PEND-TECH-010](event-publication-decisions.md) aprovada em 2026-09-29 prevalece para o boundary e mecanismo de **cada publicação**. Linhas e seções abaixo que ainda atribuem SNS/SQS a Identity↔Customer ou a Reporting/Notification no mesmo monólito são **OBSOLETE como alvo** e registram o desenho anterior/implementação a migrar. Eventos antigos de Order, pickup e `PaymentRefunded` continuam NEEDS REVIEW; ver [`conflicts.md`](../09-management/conflicts.md).

## 1. Objetivo

Definir eventos de domínio/aplicação, contratos, publishers, consumers, transporte, versionamento e idempotência. Um evento não é uma entidade JPA nem um comando disfarçado.

## 2. Convenções

### 2.1 Nomes

- Classe Java pode usar sufixo `Event`, por exemplo `OrderConfirmedEvent`.
- `eventType` externo usa nome estável allowlisted. Contratos novos usam namespace kebab-case, por exemplo `customer.registered`; nomes legados permanecem compatíveis.
- Eventos descrevem fatos no passado.
- Comandos privados, como `ProcessPendingPayment`, não são externalizados.

### 2.2 Envelope padrão

```json
{
  "eventId": "cb896296-ddde-4ebc-8c35-2066bb9a954a",
  "eventType": "OrderConfirmed",
  "occurredAt": "2026-09-01T20:00:00Z",
  "correlationId": "ed3df4ee-b7d5-4bfb-a0ec-454ec918fc55",
  "aggregateId": "c89fd4f1-b89f-49c5-847e-79155bf8b7db",
  "version": 1,
  "payload": {}
}
```

| Campo | Tipo | Regra |
|---|---|---|
| `eventId` | UUID | Novo por fato publicado; chave de idempotência de entrega |
| `eventType` | String | Nome estável e allowlisted |
| `occurredAt` | Instant ISO 8601 UTC | Momento em que o fato ocorreu, não do consumo |
| `correlationId` | UUID | Propagado da requisição/fluxo; gerado se ausente/inválido |
| `aggregateId` | UUID | Aggregate principal do evento |
| `version` | Integer | Versão do schema do payload, iniciando em 1 |
| `payload` | Object | Snapshot mínimo necessário ao consumidor |

Campos técnicos opcionais de transporte, como trace header, ficam em message attributes, não alteram o contrato de negócio.

`version` é a versão do **schema do evento**, não a versão otimista do aggregate. Eventos de estado que podem chegar fora de ordem incluem `aggregateVersion` dentro do payload; consumers guardam a maior versão aplicada e não deixam um evento antigo regredir a projeção.

### 2.3 Restrições de payload

- nunca serializar entidade JPA, proxy ou coleção lazy;
- não enviar senha, session ID, PickupCode, segredo ou credencial;
- enviar IDs e snapshots mínimos;
- dinheiro como decimal JSON/string sem perda, com currency `BRL` quando o contrato precisar;
- datas em UTC;
- CPF/endereço/telefone somente quando indispensável e aprovado; a solicitação de cadastro usa nome e telefone porque Customer precisa desses dados para criar o perfil;
- payload deve ser imutável.

## 3. Transportes

| Código | Transporte | Garantia/uso |
|---|---|---|
| `INTERNAL` | Spring Modulith event | Reação dentro da mesma aplicação |
| `EXTERNAL` | Outbox → transporte/consumidor realmente externo | Não usar somente para comunicação entre módulos do mesmo monólito; envio a provedor externo é efeito separado. |
| `RESERVED` | Contrato documentado, não emitido no MVP | Evolução sem implementar fluxo sem consumidor |

Eventos externalizados são persistidos na outbox na mesma transação da mudança válida. O dispatcher só os publica após commit.

## 4. Catálogo resumido

| Evento | Publisher | Consumers ativos | Transporte MVP |
|---|---|---|---|
| `identity.customer-registration-requested` | Identity | Customer | INTERNAL/Registry para novos efeitos; outbox somente para drain legado |
| `customer.registered` | Customer | Identity | INTERNAL/Registry para novos efeitos; outbox somente para outcome de request legado |
| `customer.registration-failed` | Customer | Identity | INTERNAL/Registry para novos efeitos; outbox somente para outcome de request legado |
| `CustomerCreated` | Customer | nenhum; Notification futuro | INTERNAL/RESERVED |
| `OrderCreated` | Order | nenhum consumidor obrigatório atual | NOT IMPLEMENTED; INTERNAL/Registry se surgir efeito aprovado |
| `OrderConfirmed` | Order | Reporting, Notification | CONFLICTING/NOT IMPLEMENTED; marco antigo de Order |
| `OrderCancelled` | Order | Reporting, Notification | NOT IMPLEMENTED; INTERNAL/Registry se contrato aprovado |
| `OrderReadyForPickup` | Order | Notification | RESERVED/CONFLICTING com BR-032 |
| `OrderDelivered` | Order | Reporting, Notification | NOT IMPLEMENTED; INTERNAL/Registry se contrato aprovado |
| `StockReserved` | Catalog | nenhum listener obrigatório | INTERNAL |
| `StockReservationFailed` | Catalog/Application | observabilidade futura | RESERVED |
| `StockReleased` | Catalog | nenhum listener obrigatório | INTERNAL |
| `StockChanged` | Catalog | Reporting, Notification | Outbox no HEAD sem handler; INTERNAL/Registry decidido |
| `PaymentCreated` | Payment | nenhum listener ativo comprovado no HEAD | INTERNAL/RESERVED |
| `payment.attempt-requested` | Payment | Payment worker | EXTERNAL/local |
| `PaymentApproved` | Payment | Order | INTERNAL |
| `PaymentRejected` | Payment | Order | INTERNAL |
| `PaymentRefunded` | Payment | Order, Reporting futuro | INTERNAL/RESERVED |
| `SaleCompleted` | Sales | Reporting, Notification | NOT IMPLEMENTED; INTERNAL/Registry se contrato aprovado |
| `SaleUpdated` | Sales | Reporting | NOT IMPLEMENTED; INTERNAL/Registry se contrato aprovado |
| `SaleDeleted` | Sales | Reporting | NOT IMPLEMENTED; INTERNAL/Registry se contrato aprovado |
| `ProductCreated` | Catalog | Reporting | Outbox no HEAD sem handler; INTERNAL/Registry decidido |
| `ProductActivated` | Catalog | Reporting | Outbox no HEAD sem handler; INTERNAL/Registry decidido |
| `ProductDeactivated` | Catalog | Reporting | Outbox no HEAD sem handler; INTERNAL/Registry decidido |
| `storefront-content.home-changed` | Storefront Content | invalidação local da Home; CDN/analytics futuro | INTERNAL/RESERVED |

Não é obrigatório haver listener para todo domain event interno; se um evento não tiver consumidor nem valor de auditoria/teste, sua implementação deve ser adiada. `StockReservationFailed` é explicitamente reservado porque uma transação revertida não pode depender da publicação do próprio evento para registrar falha.

### 4.1 Storefront Content Home Changed v1

| Item | Definição |
|---|---|
| Publisher | Storefront Content, após mutação editorial persistida |
| Consumer MVP | listener interno que invalida o cache da Home |
| Transporte MVP | INTERNAL, `AFTER_COMMIT`; não há outbox, SNS ou SQS |
| Contrato reservado | `storefront-content.home-changed` v1 para CDN/analytics futuros |
| Payload externo futuro | `storefrontId`, `aggregateType`, `aggregateId`, `aggregateVersion`, `changedAt`, `correlationId` |
| Dados proibidos | texto editorial completo, `storageId`, binário de mídia e dados comerciais do Catalog |
| Idempotência | cache invalidação é idempotente; consumidor externo futuro deduplica por `eventId` |

O evento interno atual é propositalmente mínimo e não é externalizado. A fase `AFTER_COMMIT` garante que rollback não invalida uma projeção pública válida. Storefront Content não consome eventos de Catalog e não cria uma cópia local de produtos ou categorias.

## 5. Eventos de Customer

### 5.1 Fluxo de registro Identity ↔ Customer v1

| eventType | Publisher → Consumer | Payload mínimo | Resultado |
|---|---|---|---|
| `identity.customer-registration-requested` | Identity → Customer | `userId`, `fullName`, `phone` | Customer cria o perfil de forma idempotente |
| `customer.registered` | Customer → Identity | `userId`, `customerId` | Identity ativa o User e vincula o customerId |
| `customer.registration-failed` | Customer → Identity | `userId`, `reasonCode` | Identity marca o cadastro como `FAILED` |

O contrato lógico das três publicações permanece v1. O caminho novo usa respectivamente `CustomerRegistrationRequestedEvent`, `CustomerRegisteredEvent` e `CustomerRegistrationFailedEvent`; no Registry JDBC, `event_type` é a classe Java serializada. Cada record inclui `eventId`, `correlationId`, `userId` e `occurredAt`; os demais campos estão na tabela acima. Os envelopes legados preservam `eventType` v1, `aggregateId=userId` e a mesma correlação. Senha, hash e dados de sessão nunca entram no payload. O request HTTP retorna `202 Accepted`; o cliente acompanha `PENDING`, `ACTIVE` ou `FAILED` em `/api/v1/auth/registrations/{userId}`. [Estratégia de cutover e prova](../../support/evidence/messaging/task-messaging-reliability-002-2026-09-29.md).

### 5.2 CustomerCreated v1

| Item | Definição |
|---|---|
| Publisher | Customer |
| Aggregate | Customer |
| Consumer | Nenhum no MVP; possível welcome notification futuro |
| Transporte | INTERNAL; não externalizar sem consumidor |
| Payload | `customerId`, `userId`, `createdAt` |
| Retry/DLQ | Event Publication Registry se listener surgir; sem DLQ atualmente |
| Idempotência | Consumer futuro usa `eventId` e `customerId` |

Não inclui nome completo, telefone ou endereço porque não há consumidor que precise deles.

## 6. Eventos de Order

### 6.1 OrderCreated v1

| Item | Definição |
|---|---|
| Publisher | Order |
| Aggregate | Order |
| Consumers | Nenhum externo no MVP; Payment já foi criado sincronicamente |
| Transporte | INTERNAL |
| Payload | `orderId`, `orderNumber`, `customerId`, `paymentId`, `fulfillmentType`, `total`, `currency`, `aggregateVersion`, `createdAt` |
| Retry/DLQ | Registry apenas se listener ativo; sem SQS |
| Idempotência | `orderId` único |

Esse evento não dispara reserva: a reserva já ocorreu na transação do checkout. Essa escolha evita pedido criado sem saldo e uso desnecessário de SQS.

### 6.2 OrderConfirmed v1

| Item | Definição |
|---|---|
| Publisher | Order, após PaymentApproved e consumo idempotente da reserva |
| Aggregate | Order |
| Consumers | Reporting, Notification |
| Transporte | EXTERNAL: SNS business events |
| Topic | `{env}-spacefit-business-events-v1` |
| Queues | `{env}-spacefit-reporting-v1`, `{env}-spacefit-notification-v1` |
| Payload | `orderId`, `orderNumber`, `customerId`, `customerDisplayName`, `fulfillmentType`, `subtotal`, `discount`, `deliveryFee`, `total`, `costTotalSnapshot`, `currency`, `aggregateVersion`, `confirmedAt`, `items[]` resumidos |
| Retry/DLQ | 5 receives; reporting/notification DLQs próprias |
| Idempotência | unique `(consumer_name,event_id)`; projeção também valida orderId/status |

`items[]` contém `productId?`, `productVariantId`, `productName`, `sku`, `quantity`, `unitPrice`, `unitCostSnapshot`, `totalPrice`. Não inclui endereço nem PickupCode.

### 6.3 OrderCancelled v1

| Item | Definição |
|---|---|
| Publisher | Order após liberar/devolver estoque conforme estado |
| Aggregate | Order |
| Consumers | Reporting, Notification |
| Transporte | EXTERNAL |
| Topic/queues | business topic → reporting e notification |
| Payload | `orderId`, `orderNumber`, `customerId`, `previousStatus`, `reasonCode`, `cancelledByUserId?`, `cancelledAt`, `total`, `costTotalSnapshot`, `currency`, `aggregateVersion` |
| Retry/DLQ | 5 + DLQ por consumer |
| Idempotência | evento único por transição; consumer verifica se cancelamento já aplicado |

Metadata livre de cancelamento não deve conter dado sensível; reasonCode é enum estável e texto administrativo fica no AuditLog.

### 6.4 OrderReadyForPickup v1

| Item | Definição |
|---|---|
| Publisher | Order |
| Aggregate | Order |
| Consumer | Notification |
| Transporte | EXTERNAL |
| Queue | notification |
| Payload | `orderId`, `orderNumber`, `customerId`, `aggregateVersion`, `readyAt` |
| Dado proibido | PickupCode |
| Retry/DLQ | 5 + notification DLQ |
| Idempotência | uma preparação por eventId/template version |

### 6.5 OrderDelivered v1

| Item | Definição |
|---|---|
| Publisher | Order após entrega/retirada validada |
| Aggregate | Order |
| Consumers | Reporting, Notification |
| Transporte | EXTERNAL |
| Payload | `orderId`, `orderNumber`, `customerId`, `fulfillmentType`, `aggregateVersion`, `deliveredAt`, `completedByUserId?`, `manualCompletion` |
| Retry/DLQ | 5 + DLQs |
| Idempotência | status final e eventId impedem duplicação |

## 7. Eventos de Stock

### 7.1 StockReserved v1

| Item | Definição |
|---|---|
| Publisher | Catalog |
| Aggregate | StockReservation (aggregateId pode ser reservationId) |
| Consumers | Nenhum obrigatório; Order recebe resultado síncrono |
| Transporte | INTERNAL |
| Payload | `reservationId`, `referenceType`, `referenceId`, `items[{productVariantId,quantity}]`, `reservedAt` |
| Retry/DLQ | não aplicável sem listener |
| Idempotência | unique referência/variante; mesma chamada retorna estado existente |

### 7.2 StockReservationFailed v1

Contrato reservado para observabilidade futura. Se implementado, deve ser publicado em transação separada depois que o checkout falhar, sem conter carrinho completo.

| Item | Definição |
|---|---|
| Publisher | Catalog application boundary |
| Aggregate | referência da tentativa |
| Consumers | operação/observabilidade futura |
| Transporte | RESERVED |
| Payload | `referenceType`, `referenceId?`, `unavailableItems[]`, `failedAt` |
| Retry/DLQ | definir quando houver consumer |
| Idempotência | attemptId/eventId |

### 7.3 StockReleased v1

| Item | Definição |
|---|---|
| Publisher | Catalog |
| Aggregate | StockReservation |
| Consumers | Nenhum obrigatório |
| Transporte | INTERNAL |
| Payload | `reservationId`, `referenceType`, `referenceId`, `items[]`, `releasedAt`, `reasonCode` |
| Idempotência | reserva `RELEASED` não altera saldo novamente |

### 7.4 StockChanged v1

| Item | Definição |
|---|---|
| Publisher | Catalog, após movimento persistido |
| Aggregate | Stock |
| Consumers | Reporting, Notification |
| Transporte | EXTERNAL |
| Topic/queue | business topic → reporting e notification |
| Payload | `stockMovementId`, `productVariantId`, `productName`, `variantDescription`, `sku`, `movementType`, `quantity`, `previousQuantity`, `newQuantity`, `previousReservedQuantity`, `newReservedQuantity`, `previousAvailableQuantity`, `availableQuantity`, `minimumStock`, `referenceType?`, `referenceId?`, `changedAt` |
| Retry/DLQ | 5 receives; reporting/notification DLQs próprias |
| Idempotência | `stockMovementId` e `eventId` únicos |

Notification envia alerta somente quando o saldo disponível cruza de acima de `minimumStock` para `<= minimumStock`. Movimentos seguintes enquanto a variante continuar baixa não geram novo e-mail; uma reposição acima do mínimo rearma o alerta.

## 8. Eventos de Payment

### 8.1 PaymentCreated v1

| Item | Definição |
|---|---|
| Publisher | Payment |
| Aggregate | Payment |
| Consumer | handler Fake local quando configurado; nenhum para Checkout Transparente |
| Transporte | INTERNAL via Event Publication Registry |
| Payload | `paymentId`, `referenceType`, `referenceId`, `provider`, `amount`, `currency`, `createdAt` |
| Retry/DLQ | Registry resubmission no fluxo local |
| Idempotência | handler só processa estado compatível |

Esse evento registra a criação do aggregate e não carrega instrução de pagamento.

### 8.2 payment.attempt-requested v1

| Item | Definição |
|---|---|
| Publisher | Payment, na mesma transação que cria PaymentAttempt QUEUED; replay não grava outro evento |
| Aggregate | PaymentAttempt |
| Consumer | handler Payment local para Fake; worker Mercado Pago em task posterior |
| Transporte | EXTERNAL via Outbox → SNS → SQS; transporte local equivalente no profile local |
| Topic/queue | business topic → `{env}-spacefit-payment-processing-v1` |
| Payload | `attemptId`, `paymentId`, `provider`, `method`, `requestedAt` |
| Retry/DLQ | visibility/backoff; 5 receives; payment-processing DLQ |
| Idempotência | `eventId` no consumer e `attemptId` como `X-Idempotency-Key`/`external_reference` |

Token de cartão, PAN, CVV, CPF e payload bruto do provider são proibidos no envelope. O worker carrega a instrução efêmera cifrada por `attemptId`. DLQ significa falha técnica e não publica PaymentRejected.

### 8.3 PaymentApproved v1

| Item | Definição |
|---|---|
| Publisher | Payment |
| Aggregate | Payment |
| Consumer | Order quando `referenceType=ORDER`; Sales usa fluxo síncrono no MVP |
| Transporte | INTERNAL |
| Payload | `paymentId`, `referenceType`, `referenceId`, `amount`, `currency`, `provider`, `externalPaymentId?`, `approvedAt` |
| Retry/DLQ | Event Publication Registry; operação administrativa reenvia publicação incompleta |
| Idempotência | Order verifica paymentId/status; reserva CONSUMED apenas uma vez |

### 8.4 PaymentRejected v1

| Item | Definição |
|---|---|
| Publisher | Payment |
| Aggregate | Payment |
| Consumer | Order |
| Transporte | INTERNAL |
| Payload | `paymentId`, `referenceType`, `referenceId`, `provider`, `reasonCode`, `rejectedAt` |
| Retry/DLQ | Registry |
| Idempotência | Order cancela/libera apenas se ainda aplicável; release é idempotente |

### 8.5 PaymentRefunded v1

| Item | Definição |
|---|---|
| Publisher | Payment |
| Aggregate | Payment |
| Consumers | Order; Reporting quando refund entrar no escopo |
| Transporte | INTERNAL no contrato inicial; externalização futura |
| Payload | `paymentId`, `referenceType`, `referenceId`, `amount`, `currency`, `externalPaymentId?`, `refundedAt` |
| Retry/DLQ | Registry; política externa futura |
| Idempotência | refundExternalId/eventId e estado `REFUNDED` |

Refund não é implementado com Fake no primeiro incremento, mas o estado/contrato evita acoplamento futuro do Order ao Mercado Pago.

## 9. Eventos de Sales

### 9.1 SaleCompleted v1

| Item | Definição |
|---|---|
| Publisher | Sales, depois de pagamento aprovado/registrado e baixa de estoque |
| Aggregate | CounterSale |
| Consumers | Reporting, Notification |
| Transporte | EXTERNAL |
| Topic/queue | business topic → reporting e notification |
| Payload | `saleId`, `saleNumber`, `actorUserId`, `subtotal`, `discount`, `total`, `costTotalSnapshot`, `currency`, `paymentMethod`, `aggregateVersion`, `completedAt`, `items[]` |
| Retry/DLQ | 5 receives; reporting/notification DLQs próprias |
| Idempotência | saleId/eventId únicos; projeção upsert controlado |

Itens usam snapshots equivalentes aos de Order. Dados de cliente são opcionais e não entram no evento se venda balcão for anônima.

Notification usa `SaleCompleted` para enviar à loja um e-mail-recibo idempotente com o canal Balcão, número, itens, quantidades e totais. O e-mail não é documento fiscal.

### 9.2 SaleUpdated v1

| Item | Definição |
|---|---|
| Publisher | Sales, após correção transacional de uma CounterSale |
| Aggregate | CounterSale |
| Consumer | Reporting |
| Transporte | EXTERNAL |
| Topic/queue | business topic → reporting |
| Payload | mesmos snapshots financeiros/de itens de SaleCompleted, mais `aggregateVersion`, `updatedAt`, `actorUserId` e `reason` |
| Retry/DLQ | 5 + reporting DLQ |
| Idempotência | eventId e aplicação somente de aggregateVersion mais nova |

### 9.3 SaleDeleted v1

| Item | Definição |
|---|---|
| Publisher | Sales, após exclusão lógica e devolução de estoque de uma CounterSale |
| Aggregate | CounterSale |
| Consumer | Reporting |
| Transporte | EXTERNAL |
| Topic/queue | business topic → reporting |
| Payload | `saleId`, `saleNumber`, `aggregateVersion`, `deletedAt`, `actorUserId`, `reason` |
| Retry/DLQ | 5 + reporting DLQ |
| Idempotência | eventId; projeção marca a origem como excluída uma única vez |

`SaleUpdated` e `SaleDeleted` existem apenas para venda de balcão. Não há eventos equivalentes para editar ou excluir `Order` online.

## 10. Eventos de Product

### 10.1 ProductCreated v1

| Item | Definição |
|---|---|
| Publisher | Catalog |
| Aggregate | Product |
| Consumer | Reporting |
| Transporte | EXTERNAL |
| Payload | `productId`, `categoryId`, `name`, `brand?`, `active`, `aggregateVersion`, `createdAt` |
| Retry/DLQ | 5 + reporting DLQ |
| Idempotência | upsert por productId + aggregate event version |

### 10.2 ProductActivated v1

| Item | Definição |
|---|---|
| Publisher | Catalog |
| Aggregate | Product |
| Consumer | Reporting |
| Transporte | EXTERNAL |
| Payload | `productId`, `aggregateVersion`, `activatedAt`, `actorUserId` |
| Retry/DLQ | 5 + reporting DLQ |
| Idempotência | status atual/eventId |

### 10.3 ProductDeactivated v1

| Item | Definição |
|---|---|
| Publisher | Catalog |
| Aggregate | Product |
| Consumer | Reporting |
| Transporte | EXTERNAL |
| Payload | `productId`, `aggregateVersion`, `deactivatedAt`, `actorUserId`, `reason?` |
| Retry/DLQ | 5 + reporting DLQ |
| Idempotência | status atual/eventId |

## 11. SNS subscriptions

Topic: `{env}-spacefit-business-events-v1`.

| Queue | Filter policy por `eventType` |
|---|---|
| `{env}-spacefit-customer-registration-v1` | `identity.customer-registration-requested` |
| `{env}-spacefit-identity-registration-v1` | `customer.registered`, `customer.registration-failed` |
| `{env}-spacefit-reporting-v1` | `OrderConfirmed`, `OrderCancelled`, `OrderDelivered`, `SaleCompleted`, `SaleUpdated`, `SaleDeleted`, `StockChanged`, `ProductCreated`, `ProductActivated`, `ProductDeactivated` |
| `{env}-spacefit-notification-v1` | `OrderConfirmed`, `OrderReadyForPickup`, `OrderCancelled`, `OrderDelivered`, `SaleCompleted`, `StockChanged` |
| `{env}-spacefit-payment-processing-v1` | `payment.attempt-requested` |

Raw message delivery deve ser habilitado para que o body SQS seja diretamente o EventEnvelope. `eventType`, `version` e `correlationId` também são message attributes para filtro/diagnóstico.

## 12. Versionamento

- Mudança aditiva opcional e compatível pode manter a versão.
- Remover, renomear ou mudar semântica exige nova versão.
- Consumer declara versões suportadas.
- Versão desconhecida é erro não transitório: enviar à DLQ após política curta, não retry infinito.
- Publisher mantém versão anterior durante janela de migração se houver consumer externo não atualizado.
- Não reutilizar `eventType` para fato diferente.

## 13. Idempotência

### Interna

- estado do aggregate é a primeira defesa;
- reservation tem unique por referência/variante;
- Payment só transiciona uma vez;
- PaymentAttempt deduplica `(paymentId, clientRequestId)` e o provider recebe sempre o mesmo attemptId;
- Order ignora aprovação já aplicada;
- A outbox evita perder a publicação pós-commit, mas o handler continua idempotente.

### SQS

Cada consumer possui tabela:

```text
processed_message
├── consumer_name
├── event_id
├── event_type
├── processed_at
└── aggregate_id

UNIQUE (consumer_name, event_id)
```

Transação do consumer:

1. tentar inserir chave de idempotência;
2. se já existir, confirmar mensagem sem repetir efeito;
3. aplicar projeção/preparação;
4. commit;
5. remover mensagem da SQS.

Se a transação falhar, a chave também reverte e a mensagem reaparece.

## 14. Testes de contrato de eventos

- serialização/deserialização de cada versão;
- envelope obrigatório e UUIDs válidos;
- payload sem entidade/campo sensível;
- consumer aceita duplicata sem duplicar efeito;
- eventos fora de ordem não regridem projeção;
- versão desconhecida segue política;
- filter policies entregam ao consumer correto;
- falha antes/depois do commit é recuperável;
- PaymentApproved duplicado não confirma Order duas vezes;
- payment.attempt-requested duplicado não cria duas Orders no Mercado Pago;
- payload de PaymentAttempt nunca contém token, PAN, CVV ou CPF;
- OrderConfirmed duplicado não soma receita duas vezes;
- PickupCode nunca aparece em evento ou mensagem.
