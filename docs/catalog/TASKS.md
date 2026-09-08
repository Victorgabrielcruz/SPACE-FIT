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

- [x] Criar DTOs públicos sem cost/inactive internos.
- [x] Criar DTOs admin específicos.
- [x] Implementar GET público categories/tree/products/detail.
- [x] Implementar endpoints admin Category/Product/Variant.
- [x] Implementar endpoints admin Image.
- [x] Implementar endpoints admin Stock/Movement/Adjustment.
- [x] Implementar endpoints admin Label/search/print-data.
- [x] Não criar endpoints REST de reserva/consume genéricos.
- [x] Padronizar paginação/filtros/400/403/404/409.

## 5. Database

- [x] Criar schema catalog via Flyway.
- [x] Criar category/self-FK/unique sibling indexes/checks.
- [x] Criar product/variant/image com checks/uniques/indexes.
- [x] Criar stock com unique variant e checks.
- [x] Criar reservation/header/items e uniques.
- [x] Criar stock_movement imutável e índices por variant/reference/date.
- [x] Criar label sequence/table/uniques.
- [x] Nomear constraints e validar Hibernate schema.

## 6. Events

- [x] Criar ProductCreated/Activated/Deactivated v1.
- [x] Criar StockReserved/Released/Changed v1.
- [x] Publicar somente após mudança válida/commit.
- [x] Incluir movementId/eventId/correlation sem entities.
- [x] Externalizar eventos selecionados via registry/SNS.
- [x] Testar duplicatas e payload sem cost sensível desnecessário.

## 7. Security

- [x] Configurar permissions por endpoint/caso de uso.
- [x] Garantir CUSTOMER create Product → 403.
- [x] Garantir CUSTOMER stock movement/adjustment → 403.
- [x] Derivar actor do SecurityContext.
- [x] Auditar price change, deactivate e adjustment.
- [x] Omitir cost/public inactive.
- [x] Restringir internal inventory APIs a módulos permitidos.

## 8. Validation

- [x] Validar strings/URLs/money/scale/quantities.
- [x] Validar category active/cycle/dependencies.
- [x] Normalizar SKU/barcodes/code.
- [x] Validar product ao menos uma variant.
- [x] Validar primary/order de images.
- [x] Validar reason/reference por movement type.
- [x] Validar adjustment target>=reserved.
- [x] Validar reservation item set em retry.

## 9. Tests

- [x] Testar entities/rules/use cases unitariamente.
- [x] Testar hierarchy direta/indireta/concorrente.
- [x] Testar money/effective price/SKU unique.
- [x] Testar image primary/reorder/remove.
- [x] Testar cada StockMovementType e snapshots.
- [x] Testar quantity/reserved invariants.
- [x] Testar duas compras última unidade.
- [x] Testar reservation atomic/idempotent/mismatch/consume/release.
- [x] Testar CounterSale stock consumption.
- [x] Testar Label sequence/unique/search.
- [x] Testar CUSTOMER 403 e OWNER adjust+audit.
- [x] Testar public no cost/inactive.
- [x] Testar repositories/controllers/integration/PostgreSQL/Modulith.

## 10. Integration

- [x] Expor CatalogQueryApi batch para Cart/Order.
- [x] Expor CatalogInventoryApi para Order.
- [x] Expor CatalogSalesApi para Sales.
- [x] Garantir que nenhum consumidor acesse repository/entity.
- [x] Integrar Reporting apenas por evento/low-stock query pública.
- [x] Testar transações cross-module checkout/POS.

## 11. Lançamentos públicos

- [x] Expor `CatalogStorefrontApi.getNewArrivals(limit, referenceTime)` com records imutáveis.
- [x] Implementar fallback 7 dias → 30 dias → 90 dias → latest somente quando a janela estiver vazia.
- [x] Ordenar por `createdAt DESC` e `id ASC` e limitar no PostgreSQL.
- [x] Filtrar Product, Category e ancestrais, Variant e estoque vendável por `quantity - reservedQuantity > 0`.
- [x] Reutilizar a projeção REST pública sem custo, estoque, entities ou estado administrativo.
- [x] Implementar `GET /api/v1/products/new-arrivals` com limite padrão 8 e faixa 1..24.
- [x] Criar índice parcial de produtos ativos por data de criação.
- [x] Testar fallback, limites, filtros, desempate, privacidade, SQL PostgreSQL, N+1 e fronteira Modulith.

## 12. Definition of Done

- [x] Catálogo público e admin respeitam status/permissions.
- [x] SKU/labels/images/hierarchy cumprem invariantes.
- [x] Toda alteração de estoque cria StockMovement.
- [x] Nenhum endpoint altera saldo arbitrariamente.
- [x] Reserva/consume/release são concorrentes e idempotentes.
- [x] Duas compras não consomem a última unidade.
- [x] Cost/entidades/repositories não vazam.
- [x] Migrations/testes/Modulith/outbox de eventos passam.
- [x] Documentação está atualizada.
