package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.DomainValidationException;

import java.util.Objects;
import java.util.UUID;

public record StockReservationItem(UUID productVariantId, long quantity) {

	public StockReservationItem {
		Objects.requireNonNull(productVariantId, "Reservation item variant id is required");
		if (quantity <= 0) {
			throw new DomainValidationException("Reservation item quantity must be positive");
		}
	}
}
