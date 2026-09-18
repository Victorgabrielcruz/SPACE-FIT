# Sales Module — Implementation Tasks

## 1. Domain

- [ ] Criar CounterSale, CounterSaleItem snapshots e enums.
- [ ] Criar SaleNumber/sequence format VD.
- [ ] Implementar cálculos BigDecimal/subtotal/discount zero/total/cost.
- [ ] Exigir itens/quantidades positivas.
- [ ] Preservar snapshots de cada revisão no AuditLog; nunca reescrever o histórico anterior.
- [ ] Implementar status COMPLETED/DELETED e impedir alteração de venda DELETED.

## 2. Application

- [ ] Implementar busca operacional via CatalogSalesApi.
- [ ] Implementar CreateCounterSale transacional.
- [ ] Resolver preço/custo oficiais em batch.
- [ ] Processar Fake Payment.
- [ ] Consumir estoque com reference COUNTER_SALE.
- [ ] Persistir snapshots e publicar SaleCompleted.
- [ ] Implementar list/detail.
- [ ] Implementar UpdateCounterSale com lista completa, expectedVersion, razão e delta de estoque.
- [ ] Implementar DeleteCounterSale lógico com expectedVersion, razão, devolução de estoque e auditoria.
- [ ] Rejeitar edição/exclusão de qualquer Order online nos casos de uso de Sales.

## 3. Infrastructure

- [ ] Criar adapters JPA internos e specs.
- [ ] Criar SaleNumber sequence adapter.
- [ ] Integrar locks ordenados pelo Catalog API.
- [ ] Criar mappers de search/response.

## 4. API

- [ ] Criar CreateCounterSale/Item requests sem price/cost/status.
- [ ] Criar sale responses.
- [ ] Implementar GET search, POST sale, GET list/detail, PUT e DELETE admin.
- [ ] Não criar endpoint CUSTOMER.
- [ ] Definir 400/403/404/409/422.

## 5. Database

- [ ] Criar schema sales e sale_number_seq.
- [ ] Criar counter_sale e item snapshots.
- [ ] Criar money/quantity/status checks.
- [ ] Criar uniques/índices date/status/actor/variant.
- [ ] Persistir updated_at, deleted_at e deletion_reason sem hard delete.
- [ ] Validar migrations/mappings.

## 6. Events

- [ ] Criar SaleCompleted, SaleUpdated e SaleDeleted v1 conforme EVENTS.md.
- [ ] Externalizar depois do commit.
- [ ] Testar retry/idempotência Reporting e Notification.

## 7. Security

- [ ] Exigir SALE_CREATE/SALE_READ/SALE_UPDATE/SALE_DELETE.
- [ ] Derivar actorUserId da sessão.
- [ ] CUSTOMER em qualquer endpoint Sales → 403.
- [ ] Auditar conclusão/edição/exclusão com razão e antes/depois.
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
- [ ] Testar edição por delta, concorrência e rollback.
- [ ] Testar exclusão lógica, retorno de estoque e dupla exclusão.
- [ ] Testar que compra online não pode ser editada/excluída por Sales.
- [ ] Testar SaleCompleted gerando um e-mail-recibo idempotente para a loja.
- [ ] Testar repository/controller/integration/Modulith.

## 10. Integration

- [ ] Consumir CatalogSalesApi sem repository.
- [x] Consumir PaymentApi sem provider direto na criação interna de CounterSale (Fake síncrono).
- [ ] Garantir que Reporting só consuma evento.
- [ ] Garantir que Notification receba SaleCompleted pela fila própria.
- [ ] Verificar rollback cross-module no banco único.

## 11. Definition of Done

- [ ] Venda balcão busca, calcula, paga, baixa e registra atomicamente, sem carrinho ou checkout.
- [ ] Somente venda de balcão pode ser editada/excluída, sempre com compensação e auditoria.
- [ ] Snapshots preservam preço/custo históricos.
- [ ] CUSTOMER é bloqueado; OWNER autorizado.
- [ ] Falha não deixa stock/payment/sale parcial.
- [ ] Reporting recebe eventos de criação/edição/exclusão de forma idempotente.
- [ ] Loja recebe e-mail-recibo após SaleCompleted.
- [ ] Migrations/testes/Modulith passam.
- [ ] Documentação está atualizada.
