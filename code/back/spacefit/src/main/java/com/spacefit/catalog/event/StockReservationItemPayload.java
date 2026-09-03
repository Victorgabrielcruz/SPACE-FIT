package com.spacefit.catalog.event;

import java.util.UUID;

public record StockReservationItemPayload(UUID productVariantId, long quantity) {
	public StockReservationItemPayload {
		productVariantId = CatalogEventSupport.required(productVariantId, "Variant id is required");
		if (quantity <= 0) throw new IllegalArgumentException("Reserved quantity must be positive");
	}
}
