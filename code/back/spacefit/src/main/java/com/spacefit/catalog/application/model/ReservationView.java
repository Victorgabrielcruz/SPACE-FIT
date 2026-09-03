package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.stock.StockReservation;
import com.spacefit.catalog.domain.stock.StockReservationStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReservationView(UUID id, String referenceType, UUID referenceId,
		StockReservationStatus status, Instant createdAt, Instant consumedAt, Instant releasedAt,
		List<StockItemInput> items) {

	public ReservationView {
		items = List.copyOf(items);
	}

	public static ReservationView from(StockReservation reservation) {
		return new ReservationView(reservation.id(), reservation.referenceType(), reservation.referenceId(),
				reservation.status(), reservation.createdAt(), reservation.consumedAt(), reservation.releasedAt(),
				reservation.items().stream().map(item ->
						new StockItemInput(item.productVariantId(), item.quantity())).toList());
	}
}
