package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record StockReleasedPayload(UUID reservationId, String referenceType, UUID referenceId,
		List<StockReservationItemPayload> items, Instant releasedAt, String reasonCode) {
	public StockReleasedPayload {
		reservationId = CatalogEventSupport.required(reservationId, "Reservation id is required");
		referenceType = Objects.requireNonNull(referenceType, "Reference type is required");
		referenceId = CatalogEventSupport.required(referenceId, "Reference id is required");
		items = List.copyOf(Objects.requireNonNull(items, "Reservation items are required"));
		if (items.isEmpty()) throw new IllegalArgumentException("Reservation items cannot be empty");
		releasedAt = CatalogEventSupport.required(releasedAt, "Release timestamp is required");
		reasonCode = Objects.requireNonNull(reasonCode, "Release reason code is required").strip();
		if (reasonCode.isEmpty()) throw new IllegalArgumentException("Release reason code cannot be blank");
	}
}
