package com.spacefit.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Public inventory boundary intended for Order orchestration only. */
public interface CatalogInventoryApi {

	List<CatalogOrderQuote> quoteForOrder(Collection<CatalogItemRequest> items);

	CatalogReservationResult reserve(String referenceType, UUID referenceId,
			Collection<CatalogItemRequest> items, UUID actorId, UUID correlationId);

	CatalogReservationResult consumeReservation(String referenceType, UUID referenceId,
			UUID actorId, UUID correlationId);

	CatalogReservationResult releaseReservation(String referenceType, UUID referenceId,
			UUID actorId, UUID correlationId);
}
