/**
 * Módulo Catalog do monólito modular SpaceFit.
 *
 * <p>É a fonte de verdade para produtos, variantes, categorias, imagens, estoque (stock),
 * reservas de estoque (stock reservations), movimentações de estoque (stock movements) e labels
 * (etiquetas) de um e-commerce de produtos fitness/esportivos.
 *
 * <p>Expõe às demais partes do monólito (Cart, Order, Sales/POS, Reporting) apenas APIs
 * internas baseadas em records/snapshots imutáveis — {@link com.spacefit.catalog.CatalogQueryApi},
 * {@link com.spacefit.catalog.CatalogStorefrontApi}, {@link com.spacefit.catalog.CatalogInventoryApi}
 * e {@link com.spacefit.catalog.CatalogSalesApi} — sem revelar entidades JPA ou repositories
 * internos, respeitando os limites do módulo definidos pelo Spring Modulith.
 *
 * <p>Também compõe a seção pública de "New Arrivals" (lançamentos) para a vitrine, com fallback
 * de janela de tempo (7/30/90 dias), calcula o preço efetivo de uma variante
 * ({@code variant.price ?? product.promotionalPrice ?? product.price}) e o estoque disponível
 * ({@code quantity - reservedQuantity}).
 */
@org.springframework.modulith.ApplicationModule(
		displayName = "Catalog",
		allowedDependencies = {"messaging", "shared"})
package com.spacefit.catalog;
