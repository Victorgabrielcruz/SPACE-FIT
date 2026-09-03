# Catalog Module — Implementation Tasks

## 1. Domain

- [x] Criar Category com active/hierarquia e impedir ciclos/nome irmão duplicado.
- [x] Criar Product com price/promotional/status/featured/version.
- [x] Criar ProductVariant com SKU unique, color/size, barcode, cost e price override.
- [x] Criar ProductImage com position/primary.
- [x] Criar Stock com quantity/reserved/minimum e invariantes.
- [x] Criar StockReservation/header/items/status idempotente.
- [x] Criar StockMovement append-only com snapshots físico/reservado.
- [x] Criar Label uma por Variant e generator code.
- [x] Implementar preço efetivo e vendabilidade.
- [x] Implementar semântica de cada StockMovementType.

## 2. Application

- [x] Implementar CRUD/status/move/tree Category.
- [x] Implementar CRUD/status/featured/search Product e Variant.
- [x] Criar Product com variants/Stocks atomicamente.
- [x] Implementar add/update/reorder/primary/remove Image.
- [x] Implementar generate/find/status/print-data Label.
- [x] Implementar entry/return/damage/adjust/minimum Stock.
- [x] Implementar list stock/low/movements.
- [x] Implementar reserve all-or-nothing com locks ordenados.
- [x] Implementar consume/release reservation idempotentes.
- [x] Implementar consume CounterSale atômico.
- [x] Implementar batch quote/search para Order/Cart/Sales.

## 3. Infrastructure

- [x] Criar packages/ports/adapters/repositories internos.
- [x] Implementar JPA mappings lazy/projections/specifications.
- [x] Implementar pessimistic lock Stock e lock de hierarchy/images.
- [x] Implementar label sequence adapter.
- [x] Traduzir constraint violations por nome.
- [x] Evitar N+1 em public/admin details.
- [x] Integrar Clock/CurrentActor/AuditApi.

## 4. API

- [ ] Criar DTOs públicos sem cost/inactive internos.
- [ ] Criar DTOs admin específicos.
- [ ] Implementar GET público categories/tree/products/detail.
- [ ] Implementar endpoints admin Category/Product/Variant.
- [ ] Implementar endpoints admin Image.
- [ ] Implementar endpoints admin Stock/Movement/Adjustment.
- [ ] Implementar endpoints admin Label/search/print-data.
- [ ] Não criar endpoints REST de reserva/consume genéricos.
- [ ] Padronizar paginação/filtros/400/403/404/409.

## 5. Database

- [ ] Criar schema catalog via Flyway.
- [ ] Criar category/self-FK/unique sibling indexes/checks.
- [ ] Criar product/variant/image com checks/uniques/indexes.
- [ ] Criar stock com unique variant e checks.
- [ ] Criar reservation/header/items e uniques.
- [ ] Criar stock_movement imutável e índices por variant/reference/date.
- [ ] Criar label sequence/table/uniques.
- [ ] Nomear constraints e validar Hibernate schema.

## 6. Events

- [ ] Criar ProductCreated/Activated/Deactivated v1.
- [ ] Criar StockReserved/Released/Changed v1.
- [ ] Publicar somente após mudança válida/commit.
- [ ] Incluir movementId/eventId/correlation sem entities.
- [ ] Externalizar eventos selecionados via registry/SNS.
- [ ] Testar duplicatas e payload sem cost sensível desnecessário.

## 7. Security

- [ ] Configurar permissions por endpoint/caso de uso.
- [ ] Garantir CUSTOMER create Product → 403.
- [ ] Garantir CUSTOMER stock movement/adjustment → 403.
- [ ] Derivar actor do SecurityContext.
- [ ] Auditar price change, deactivate e adjustment.
- [ ] Omitir cost/public inactive.
- [ ] Restringir internal inventory APIs a módulos permitidos.

## 8. Validation

- [ ] Validar strings/URLs/money/scale/quantities.
- [ ] Validar category active/cycle/dependencies.
- [ ] Normalizar SKU/barcodes/code.
- [ ] Validar product ao menos uma variant.
- [ ] Validar primary/order de images.
- [ ] Validar reason/reference por movement type.
- [ ] Validar adjustment target>=reserved.
- [ ] Validar reservation item set em retry.

## 9. Tests

- [ ] Testar entities/rules/use cases unitariamente.
- [ ] Testar hierarchy direta/indireta/concorrente.
- [ ] Testar money/effective price/SKU unique.
- [ ] Testar image primary/reorder/remove.
- [ ] Testar cada StockMovementType e snapshots.
- [ ] Testar quantity/reserved invariants.
- [ ] Testar duas compras última unidade.
- [ ] Testar reservation atomic/idempotent/mismatch/consume/release.
- [ ] Testar CounterSale stock consumption.
- [ ] Testar Label sequence/unique/search.
- [ ] Testar CUSTOMER 403 e OWNER adjust+audit.
- [ ] Testar public no cost/inactive.
- [ ] Testar repositories/controllers/integration/PostgreSQL/Modulith.

## 10. Integration

- [ ] Expor CatalogQueryApi batch para Cart/Order.
- [ ] Expor CatalogInventoryApi para Order.
- [ ] Expor CatalogSalesApi para Sales.
- [ ] Garantir que nenhum consumidor acesse repository/entity.
- [ ] Integrar Reporting apenas por evento/low-stock query pública.
- [ ] Testar transações cross-module checkout/POS.

## 11. Definition of Done

- [ ] Catálogo público e admin respeitam status/permissions.
- [ ] SKU/labels/images/hierarchy cumprem invariantes.
- [ ] Toda alteração de estoque cria StockMovement.
- [ ] Nenhum endpoint altera saldo arbitrariamente.
- [ ] Reserva/consume/release são concorrentes e idempotentes.
- [ ] Duas compras não consomem a última unidade.
- [ ] Cost/entidades/repositories não vazam.
- [ ] Migrations/testes/Modulith/Event Registry passam.
- [ ] Documentação está atualizada.
