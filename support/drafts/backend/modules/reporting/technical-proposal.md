# Reporting Module — Technical Documentation

> **Classificação documental:** DRAFT / NOT IMPLEMENTED. O módulo descrito não foi encontrado no código atual; preserve este arquivo como proposta, não como comportamento existente.

## 1. Objetivo

O módulo `reporting` fornece dashboard e consultas gerenciais a partir de projeções próprias. Ele não é fonte oficial de pedido, pagamento ou estoque e não acessa repositories desses módulos.

## 2. Escopo e não escopo

### Incluído

- faturamento diário/mensal/período;
- número de vendas e ticket médio;
- canais ONLINE/POS;
- custo histórico e lucro estimado;
- produtos mais vendidos;
- estoque baixo via consulta atual Catalog;
- projeções idempotentes por evento;
- freshness/lastUpdated.

### Não incluído

- contabilidade, impostos, fluxo de caixa ou DRE;
- custo operacional, folha, aluguel e taxa real de provider;
- BI/data warehouse;
- previsão/ML;
- edição de Order/Sale/Stock.

## 3. Definições financeiras

### Revenue (faturamento)

```text
Revenue = soma do total das vendas válidas reconhecidas
```

- ONLINE é reconhecida em `OrderConfirmed`;
- POS é reconhecida em `SaleCompleted`, substituída pela versão mais nova em `SaleUpdated` e removida dos totais por `SaleDeleted`;
- cancelamento/refund de Order futuro subtrai somente fato antes reconhecido;
- deliveryFee incluída no total pago/faturamento;
- não contar OrderCreated/PENDING_PAYMENT;
- não contar OrderDelivered novamente.

### Cost

```text
Cost = soma(unitCostSnapshot × quantity) das vendas válidas
```

Nunca consultar custo atual da ProductVariant para reprocessar venda antiga.

### Estimated Profit

```text
EstimatedProfit = Revenue - Cost
```

É margem estimada bruta, não lucro contábil: não desconta impostos, gateway, frete real, aluguel, perdas ou despesas. A UI/API deve usar o nome “lucro estimado”.

### Average Ticket

```text
AverageTicket = Revenue / ValidSalesCount
```

Com zero vendas, retorna `0.00`, não divide por zero.

## 4. Modelo de leitura

### SalesFact

Um registro por fonte reconhecida:

- sourceType ORDER/COUNTER_SALE;
- sourceId unique;
- publicNumber;
- channel ONLINE/POS;
- status RECOGNIZED/CANCELLED/REFUNDED;
- businessDate em America/Sao_Paulo;
- revenue, cost, estimatedProfit;
- itemsCount;
- occurredAt/aggregateVersion/updatedAt.

### SalesFactItem

- salesFactId;
- productVariantId/productId quando disponível;
- productName/SKU snapshot;
- quantity;
- revenue/cost snapshots.

### DailySalesSummary

Projeção opcional incremental por `businessDate + channel`: revenue, cost, estimatedProfit, salesCount, itemsCount, updatedAt. Deve ser reconstruível a partir de SalesFact.

### ProductSalesSummary

Acumula quantidade/revenue/cost por variant snapshot, reconstruível a partir dos facts.

### ProcessedMessage

Unique `(consumerName,eventId)`, na mesma transação da aplicação do evento.

### ProjectionCheckpoint

Status/freshness/rebuild da projeção. Não é offset SQS.

## 5. UML

```plantuml
@startuml
title Reporting Module

class SalesFact <<Projection>> {
  sourceType: String
  sourceId: UUID
  publicNumber: String
  channel: String
  status: String
  businessDate: LocalDate
  revenue: BigDecimal
  cost: BigDecimal
  estimatedProfit: BigDecimal
  itemsCount: long
  aggregateVersion: long
  occurredAt: Instant
}

class SalesFactItem <<Projection>> {
  productVariantId: UUID
  productName: String
  sku: String
  quantity: long
  revenue: BigDecimal
  cost: BigDecimal
}

class DailySalesSummary <<Projection>>
class ProductSalesSummary <<Projection>>
class ProcessedMessage <<Idempotency>>

SalesFact "1" *-- "1..*" SalesFactItem
SalesFact ..> DailySalesSummary : rebuild/update
SalesFactItem ..> ProductSalesSummary : rebuild/update
@enduml
```

## 6. Regras de projeção

1. Cada eventId é aplicado no máximo uma vez por consumer.
2. SourceId evita duas receitas para o mesmo Order/Sale mesmo com eventId diferente incorreto.
3. `aggregateVersion` impede evento antigo de regredir status.
4. OrderConfirmed cria/reconhece fact ONLINE.
5. OrderCancelled só subtrai se fact estava RECOGNIZED; senão registra tombstone/version para não reconhecer evento mais antigo posterior.
6. OrderDelivered atualiza dimensão operacional, não revenue.
7. SaleCompleted cria fact POS.
8. SaleUpdated substitui fact/itens POS e recalcula resumos pela diferença, somente se aggregateVersion for mais nova.
9. SaleDeleted marca o fact POS como excluído e remove sua contribuição dos resumos sem apagar a trilha projetada.
10. StockChanged não altera revenue; pode alimentar indicadores operacionais.
11. Todos cálculos usam BigDecimal/scale explícita.
12. Business date converte occurredAt para `America/Sao_Paulo`.
13. Projection failure não reverte venda.
14. Dashboard informa `lastUpdatedAt` e pode estar eventual.

## 7. Consumo de eventos

Profile local: listeners Spring Modulith chamam handlers. Profile AWS: `{env}-spacefit-reporting-v1` SQS. São mutuamente exclusivos.

Eventos:

- OrderConfirmed, OrderCancelled, OrderDelivered;
- SaleCompleted, SaleUpdated, SaleDeleted;
- StockChanged;
- ProductCreated/Activated/Deactivated.

Transação por mensagem:

1. validar envelope/version;
2. inserir ProcessedMessage;
3. aplicar/upsert fact/item/summary;
4. commit;
5. ACK/DeleteMessage.

## 8. Casos de uso

- `ApplyOrderConfirmed`, `ApplyOrderCancelled`, `ApplySaleCompleted`, `ApplySaleUpdated`, `ApplySaleDeleted`.
- `ApplyProductEvent`, `ApplyStockChanged` quando projeção exigir.
- `GetDashboard(period)`.
- `GetSalesSummary(from,to,channel)`.
- `GetTopSellingProducts(from,to,limit,channel?)`.
- `GetLowStock`: chama Catalog read API em tempo real.
- `GetProjectionStatus`.
- `RebuildSummariesFromFacts` administrativo/auditado.

Rebuild de facts a partir das fontes exigiria export API/event replay futuro; o MVP preserva facts e reconstrói apenas summaries derivadas.

## 9. API pública interna

Nenhuma API Java pública é necessária no MVP. Reporting é terminal de leitura: recebe eventos e expõe REST administrativo. Outro módulo não consulta suas projections para tomar decisão transacional.

## 10. REST API

Todos exigem REPORT_READ.

| Método/URL | Objetivo |
|---|---|
| `GET /api/v1/admin/reports/dashboard?period=today|month` | cards principais |
| `GET /api/v1/admin/reports/sales?from=&to=&channel=` | resumo/período |
| `GET /api/v1/admin/reports/top-products?from=&to=&limit=&channel=` | ranking |
| `GET /api/v1/admin/reports/low-stock?page=&size=` | estoque baixo atual Catalog |
| `GET /api/v1/admin/reports/projection-status` | freshness/saúde lógica |
| `POST /api/v1/admin/reports/rebuild-summaries` | rebuild controlado, permission/audit OWNER |

DashboardResponse:

- revenue;
- salesCount;
- averageTicket;
- onlineRevenue/onlineSales;
- posRevenue/posSales;
- cost;
- estimatedProfit;
- topProducts resumo;
- lowStockCount quando disponível;
- period/timezone/lastUpdatedAt.

## 11. DTOs

- `DashboardResponse`, `MetricValueResponse`;
- `SalesSummaryResponse`, `ChannelSummaryResponse`;
- `TopProductResponse`;
- `LowStockReportResponse` adaptado de Catalog sem entity;
- `ProjectionStatusResponse`;
- money como BigDecimal/BRL, datas LocalDate/Instant claras.

## 12. Repositories

Somente repositories de projeções Reporting. Nunca repository Order/Sales/Catalog. Queries agregadas usam SQL/JPQL projections adequadas e timezone explícito.

## 13. Transações, concorrência e idempotência

- unique processed message e source;
- row lock/upsert em summary por date/channel;
- consumers concorrentes não somam duas vezes;
- preferir facts como verdade da projeção e recalcular summary da linha afetada se atualização incremental ficar complexa;
- evento out-of-order compara aggregateVersion;
- batch/rebuild usa lock lógico ProjectionCheckpoint para impedir dois rebuilds.

## 14. Segurança

- REPORT_READ obrigatório; CUSTOMER recebe 403;
- dados agregados por padrão;
- detalhe não expõe PII/customer;
- rebuild exige OWNER/permission administrativa equivalente e AuditLog;
- query range/limit possui máximos para evitar abuso;
- CSV/export não entra no MVP.

## 15. Exceptions

- `InvalidReportPeriodException` → 400;
- `ProjectionNotReadyException` → 503/409 conforme API;
- `UnsupportedEventVersionException` → retry curto/DLQ;
- `ProjectionConflictException` → retry;
- `ReportRebuildAlreadyRunningException` → 409.

## 16. Migrations e testes

Migrations criam facts/items/summaries/idempotency/checkpoint e índices. Projeções não têm FKs cross-module.

Testes:

- definições de revenue/cost/profit/ticket;
- online vs POS;
- custo snapshot, nunca Catalog atual;
- evento duplicado uma vez;
- cancelamento subtrai uma vez;
- evento fora de ordem não regride;
- timezone na virada do dia;
- local/SQS mesmos handlers;
- DLQ/schema inválido;
- CUSTOMER 403, OWNER permitido;
- low stock via Catalog API;
- repository/controller/module tests.

## 17. Decisões/evoluções

- Reporting usa CQRS leve/projeções porque é leitura derivada, sem novo serviço.
- Revenue reconhecida em confirmação/conclusão, não criação.
- Profit é explicitamente estimado.
- Facts preservam rebuild local de summaries.
- Futuro: refund, despesas/taxas, CSV, comparação período, estoque histórico e data warehouse, somente por requisito.
