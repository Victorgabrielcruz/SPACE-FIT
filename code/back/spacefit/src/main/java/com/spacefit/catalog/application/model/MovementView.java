package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockMovementType;

import java.time.Instant;
import java.util.UUID;

public record MovementView(UUID id, UUID productVariantId, StockMovementType type, long quantity,
		long previousQuantity, long newQuantity, long previousReservedQuantity,
		long newReservedQuantity, String referenceType, UUID referenceId, String reason,
		UUID createdBy, Instant createdAt) {

	public static MovementView from(StockMovement movement) {
		return new MovementView(movement.id(), movement.productVariantId(), movement.type(),
				movement.quantity(), movement.previousQuantity(), movement.newQuantity(),
				movement.previousReservedQuantity(), movement.newReservedQuantity(),
				movement.referenceType(), movement.referenceId(), movement.reason(),
				movement.createdBy(), movement.createdAt());
	}
}
