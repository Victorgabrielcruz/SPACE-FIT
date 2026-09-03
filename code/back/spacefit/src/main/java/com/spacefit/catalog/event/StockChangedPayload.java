package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record StockChangedPayload(UUID stockMovementId, UUID productVariantId,
		String movementType, long quantity, long previousQuantity, long newQuantity,
		long previousReservedQuantity, long newReservedQuantity, long availableQuantity,
		long minimumStock, String referenceType, UUID referenceId, Instant changedAt) {
	public StockChangedPayload {
		stockMovementId = CatalogEventSupport.required(stockMovementId, "Stock movement id is required");
		productVariantId = CatalogEventSupport.required(productVariantId, "Variant id is required");
		movementType = Objects.requireNonNull(movementType, "Movement type is required");
		if (!movementType.matches("^[A-Z][A-Z0-9_]*$")) {
			throw new IllegalArgumentException("Movement type is invalid");
		}
		if (quantity <= 0 || previousQuantity < 0 || newQuantity < 0
				|| previousReservedQuantity < 0 || newReservedQuantity < 0
				|| availableQuantity != newQuantity - newReservedQuantity || minimumStock < 0) {
			throw new IllegalArgumentException("StockChanged quantities are inconsistent");
		}
		if ((referenceType == null) != (referenceId == null)) {
			throw new IllegalArgumentException("StockChanged reference must be complete");
		}
		changedAt = CatalogEventSupport.required(changedAt, "Stock change timestamp is required");
	}
}
