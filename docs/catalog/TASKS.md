# Catalog Module — Implementation Tasks

## 1. Domain

- [ ] Criar Category com active/hierarquia e impedir ciclos/nome irmão duplicado.
- [ ] Criar Product com price/promotional/status/featured/version.
- [ ] Criar ProductVariant com SKU unique, color/size, barcode, cost e price override.
- [ ] Criar ProductImage com position/primary.
- [ ] Criar Stock com quantity/reserved/minimum e invariantes.
- [ ] Criar StockReservation/header/items/status idempotente.
- [ ] Criar StockMovement append-only com snapshots físico/reservado.
- [ ] Criar Label uma por Variant e generator code.
- [ ] Implementar preço efetivo e vendabilidade.
- [ ] Implementar semântica de cada StockMovementType.

## 2. Application

- [ ] Implementar CRUD/status/move/tree Category.
- [ ] Implementar CRUD/status/featured/search Product e Variant.
- [ ] Criar Product com variants/Stocks atomicamente.
- [ ] Implementar add/update/reorder/primary/remove Image.
- [ ] Implementar generate/find/status/print-data Label.
- [ ] Implementar entry/return/damage/adjust/minimum Stock.
- [ ] Implementar list stock/low/movements.
- [ ] Implementar reserve all-or-nothing com locks ordenados.
- [ ] Implementar consume/release reservation idempotentes.
- [ ] Implementar consume CounterSale atômico.
- [ ] Implementar batch quote/search para Order/Cart/Sales.

## 3. Infrastructure

- [ ] Criar packages/ports/adapters/repositories internos.
- [ ] Implementar JPA mappings lazy/projections/specifications.
- [ ] Implementar pessimistic lock Stock e lock de hierarchy/images.
- [ ] Implementar label sequence adapter.
- [ ] Traduzir constraint violations por nome.
- [ ] Evitar N+1 em public/admin details.
- [ ] Integrar Clock/CurrentActor/AuditApi.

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

