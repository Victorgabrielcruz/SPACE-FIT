package com.spacefit.catalog;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Idempotent inventory reservation result without exposing the domain aggregate. */
public record CatalogReservationResult(UUID reservationId, String referenceType, UUID referenceId,
		String status, Instant createdAt, Instant consumedAt, Instant releasedAt,
		List<CatalogItemRequest> items) {

	public CatalogReservationResult {
		items = List.copyOf(items);
	}
}
