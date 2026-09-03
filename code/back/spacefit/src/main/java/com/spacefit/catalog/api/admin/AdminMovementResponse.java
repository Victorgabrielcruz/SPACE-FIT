package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.MovementView;
import com.spacefit.catalog.domain.stock.StockMovementType;

import java.time.Instant;
import java.util.UUID;

public record AdminMovementResponse(UUID id, UUID productVariantId, StockMovementType type, long quantity,
		long previousQuantity, long newQuantity, long previousReservedQuantity, long newReservedQuantity,
		String referenceType, UUID referenceId, String reason, UUID createdBy, Instant createdAt) {

	static AdminMovementResponse from(MovementView view) {
		return new AdminMovementResponse(view.id(), view.productVariantId(), view.type(), view.quantity(),
				view.previousQuantity(), view.newQuantity(), view.previousReservedQuantity(),
				view.newReservedQuantity(), view.referenceType(), view.referenceId(), view.reason(),
				view.createdBy(), view.createdAt());
	}
}
