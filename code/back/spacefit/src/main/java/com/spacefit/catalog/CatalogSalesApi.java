package com.spacefit.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Public boundary for point-of-sale search, pricing and atomic stock consumption. */
public interface CatalogSalesApi {

	List<CatalogSalesItem> search(String query, int limit);

	List<CatalogSalesItem> quoteForSale(Collection<CatalogItemRequest> items);

	List<CatalogInventoryMovement> consumeCounterSale(UUID saleId,
			Collection<CatalogItemRequest> items, UUID actorId, UUID correlationId);
}
