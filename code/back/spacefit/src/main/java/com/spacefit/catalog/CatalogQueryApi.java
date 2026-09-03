package com.spacefit.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Public read boundary for Cart, Order and Reporting. */
public interface CatalogQueryApi {

	List<CatalogQuote> quoteVariants(Collection<CatalogItemRequest> items);

	CatalogProductSnapshot getProduct(UUID productId);

	CatalogVariantSnapshot findVariant(String skuBarcodeOrLabel);

	List<CatalogStockSnapshot> lowStock();
}
