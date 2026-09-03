package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.StockView;

import java.time.Instant;
import java.util.UUID;

public record AdminStockResponse(UUID id, UUID productVariantId, long quantity, long reservedQuantity,
		long availableQuantity, long minimumStock, boolean lowStock, Instant updatedAt) {

	static AdminStockResponse from(StockView view) {
		return new AdminStockResponse(view.id(), view.productVariantId(), view.quantity(), view.reservedQuantity(),
				view.availableQuantity(), view.minimumStock(), view.lowStock(), view.updatedAt());
	}
}
