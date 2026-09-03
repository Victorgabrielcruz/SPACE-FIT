package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record StockReservedPayload(UUID reservationId, String referenceType, UUID referenceId,
		List<StockReservationItemPayload> items, Instant reservedAt) {
	public StockReservedPayload {
		reservationId = CatalogEventSupport.required(reservationId, "Reservation id is required");
		referenceType = Objects.requireNonNull(referenceType, "Reference type is required");
		referenceId = CatalogEventSupport.required(referenceId, "Reference id is required");
		items = List.copyOf(Objects.requireNonNull(items, "Reservation items are required"));
		if (items.isEmpty()) throw new IllegalArgumentException("Reservation items cannot be empty");
		reservedAt = CatalogEventSupport.required(reservedAt, "Reservation timestamp is required");
	}
}
