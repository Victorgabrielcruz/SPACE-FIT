# Reporting Module — Implementation Tasks

## 1. Domain

- [ ] Definir Revenue/Cost/EstimatedProfit/AverageTicket com BigDecimal.
- [ ] Criar SalesFact/SalesFactItem projections.
- [ ] Criar DailySalesSummary/ProductSalesSummary.
- [ ] Criar ProcessedMessage/ProjectionCheckpoint.
- [ ] Definir channel/status/businessDate America/Sao_Paulo.
- [ ] Implementar regras de reconhecimento/cancelamento sem dupla soma.

## 2. Application

- [ ] Implementar handlers OrderConfirmed/Cancelled/Delivered.
- [ ] Implementar handlers SaleCompleted/SaleUpdated/SaleDeleted com aggregateVersion.
- [ ] Recalcular projeções por delta na edição e remover contribuição na exclusão lógica da venda de balcão.
- [ ] Implementar handlers Product/Stock necessários.
- [ ] Implementar dashboard/sales summary/top products.
- [ ] Implementar low stock via Catalog API.
- [ ] Implementar projection status/freshness.
- [ ] Implementar rebuild de summaries a partir dos facts.
- [ ] Implementar consulta da visão geral da proprietária pela data de negócio selecionada, combinando indicadores do dia e do mês correspondente.
- [ ] Implementar criação/atualização da meta mensal com valor monetário positivo e histórico de `updatedAt`.

## 3. Infrastructure

- [ ] Criar repositories/queries de projeção.
- [ ] Criar consumer handler compartilhado entre local/AWS.
- [ ] Implementar SQS adapter, validation e ACK correto.
- [ ] Implementar unique/upsert/locks concorrentes.
- [ ] Configurar timezone/Clock.

## 4. API

- [ ] Criar Dashboard/Sales/Top/LowStock/Status DTOs.
- [ ] Implementar endpoints `/api/v1/admin/reports/**`.
- [ ] Validar ranges/channel/limit/paginação.
- [ ] Expor lastUpdatedAt/timezone.
- [ ] Não expor PII ou entities.
- [ ] Definir e implementar o contrato consumido pelo painel em `GET /api/v1/admin/dashboard/summary?date=YYYY-MM-DD`, conciliando-o com o prefixo público de Reporting sem duplicar regra de negócio.
- [ ] Implementar `PUT /api/v1/admin/dashboard/monthly-goals/{yyyy-MM}` com body `{ "amount": number }` e resposta contendo `month`, `amount` e `updatedAt`.
- [ ] Documentar os DTOs da visão geral, inclusive faturamento diário/mensal, meta, pedidos a despachar, estoque crítico, timezone e freshness da projeção.

## 5. Database

- [ ] Criar schema reporting.
- [ ] Criar sales_fact e fact_item com unique source.
- [ ] Criar daily/product summaries.
- [ ] Criar processed_message unique consumer/event.
- [ ] Criar projection_checkpoint e índices.
- [ ] Validar migrations/PostgreSQL.
- [ ] Persistir metas mensais com mês único, valor `BigDecimal`, auditoria de criação/alteração e migration correspondente.

## 6. Events

- [ ] Consumir catálogo conforme EVENTS.md.
- [ ] Suportar profile local e AWS mutuamente exclusivos.
- [ ] Validar event schema/version/aggregateVersion.
- [ ] Configurar SNS filter/Reporting queue/DLQ.
- [ ] Implementar retry/idempotência/out-of-order.

## 7. Security

- [ ] Exigir REPORT_READ em todas consultas.
- [ ] Exigir/auditar permission de rebuild.
- [ ] Testar CUSTOMER dashboard → 403.
- [ ] Limitar ranges/volumes.
- [ ] Garantir respostas agregadas sem PII.
- [ ] Restringir a alteração da meta mensal à proprietária ou a uma permission administrativa específica de Reporting.

## 8. Validation

- [ ] Validar datas, from<=to, timezone fixa e limits.
- [ ] Validar dinheiro/scale e divisão por zero.
- [ ] Validar payload externo antes da transação.
- [ ] Classificar erro retryable/permanent.

## 9. Tests

- [ ] Testar todas fórmulas e zero sales.
- [ ] Testar revenue online/POS e custo snapshot.
- [ ] Testar duplicata/eventId/sourceId.
- [ ] Testar cancelamento/refund futuro sem dupla subtração.
- [ ] Testar out-of-order aggregateVersion.
- [ ] Testar timezone em limites do dia/mês.
- [ ] Testar local e SQS adapters com mesmo handler.
- [ ] Testar DLQ/retry/schema desconhecido.
- [ ] Testar CUSTOMER 403/OWNER permitido.
- [ ] Testar repository/controller/module architecture.
- [ ] Testar o filtro `date` da visão geral nos limites de dia e mês em `America/Sao_Paulo`.
- [ ] Testar criação e atualização idempotente da meta mensal, valor inválido, concorrência e autorização.

## 10. Integration

- [ ] Consumir eventos sem acessar repositories publishers.
- [ ] Integrar low stock somente via CatalogQuery API.
- [ ] Configurar externalizer SNS/queue filter.
- [ ] Exibir projection freshness no dashboard.

## 11. Definition of Done

- [ ] Dashboard calcula métricas conforme definições oficiais.
- [ ] Custo histórico sustenta lucro estimado.
- [ ] Eventos duplicados/out-of-order não corrompem projeção.
- [ ] Reporting eventual não afeta transação de venda.
- [ ] Segurança e limites estão corretos.
- [ ] Migrations/testes/Modulith/SQS profile passam.
- [ ] Documentação está atualizada.
