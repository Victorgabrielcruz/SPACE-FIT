# Sales Module — Implementation Tasks

## 1. Domain

- [ ] Criar CounterSale, CounterSaleItem snapshots e enums.
- [ ] Criar SaleNumber/sequence format VD.
- [ ] Implementar cálculos BigDecimal/subtotal/discount zero/total/cost.
- [ ] Exigir itens/quantidades positivas.
- [ ] Tornar snapshots imutáveis.
- [ ] Não implementar cancelamento sem reversão completa.

## 2. Application

- [ ] Implementar busca operacional via CatalogSalesApi.
- [ ] Implementar CreateCounterSale transacional.
- [ ] Resolver preço/custo oficiais em batch.
- [ ] Processar Fake Payment.
- [ ] Consumir estoque com reference COUNTER_SALE.
- [ ] Persistir snapshots e publicar SaleCompleted.
- [ ] Implementar list/detail.

## 3. Infrastructure

- [ ] Criar adapters JPA internos e specs.
- [ ] Criar SaleNumber sequence adapter.
- [ ] Integrar locks ordenados pelo Catalog API.
- [ ] Criar mappers de search/response.

## 4. API

- [ ] Criar CreateCounterSale/Item requests sem price/cost/status.
- [ ] Criar sale responses.
- [ ] Implementar GET search, POST sale, GET list/detail admin.
- [ ] Não criar endpoint CUSTOMER.
- [ ] Definir 400/403/404/409/422.

## 5. Database

- [ ] Criar schema sales e sale_number_seq.
- [ ] Criar counter_sale e item snapshots.
- [ ] Criar money/quantity/status checks.
- [ ] Criar uniques/índices date/status/actor/variant.
- [ ] Validar migrations/mappings.

## 6. Events

- [ ] Criar SaleCompleted v1 conforme EVENTS.md.
- [ ] Externalizar depois do commit.
- [ ] Testar retry/idempotência Reporting.
- [ ] Não criar SaleCancelled antes do fluxo de reversão.

## 7. Security

- [ ] Exigir SALE_CREATE/SALE_READ.
- [ ] Derivar actorUserId da sessão.
- [ ] CUSTOMER em qualquer endpoint Sales → 403.
- [ ] Auditar conclusão/reversão futura.
- [ ] Não expor cost sem autorização.

## 8. Validation

- [ ] Validar lista não vazia/quantity/provider ativo.
- [ ] Validar variants ativas/disponíveis.
- [ ] Ignorar/rejeitar valores comerciais enviados pelo cliente.
- [ ] Rejeitar métodos de pagamento não implementados.

## 9. Tests

- [ ] Testar domain/cálculos/snapshots.
- [ ] Testar search por todos os identificadores.
- [ ] Testar preço/custo oficial.
- [ ] Testar Payment rejected e rollback.
- [ ] Testar baixa/movimento COUNTER_SALE.
- [ ] Testar concorrência última unidade.
- [ ] Testar CUSTOMER 403 e OWNER permitido/audit.
- [ ] Testar SaleCompleted/Reporting idempotente.
- [ ] Testar repository/controller/integration/Modulith.

## 10. Integration

- [ ] Consumir CatalogSalesApi sem repository.
- [ ] Consumir PaymentApi sem provider direto.
- [ ] Garantir que Reporting só consuma evento.
- [ ] Verificar rollback cross-module no banco único.

## 11. Definition of Done

- [ ] Venda balcão busca, calcula, paga, baixa e registra atomicamente.
- [ ] Snapshots preservam preço/custo históricos.
- [ ] CUSTOMER é bloqueado; OWNER autorizado.
- [ ] Falha não deixa stock/payment/sale parcial.
- [ ] Reporting recebe evento idempotente.
- [ ] Migrations/testes/Modulith passam.
- [ ] Documentação está atualizada.

