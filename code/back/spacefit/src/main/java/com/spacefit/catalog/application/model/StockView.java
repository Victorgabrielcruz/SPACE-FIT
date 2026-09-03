package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.stock.Stock;

import java.time.Instant;
import java.util.UUID;

public record StockView(UUID id, UUID productVariantId, long quantity, long reservedQuantity,
		long availableQuantity, long minimumStock, boolean lowStock, Instant updatedAt) {

	public static StockView from(Stock stock) {
		return new StockView(stock.id(), stock.productVariantId(), stock.quantity(), stock.reservedQuantity(),
				stock.availableQuantity(), stock.minimumStock(), stock.lowStock(), stock.updatedAt());
	}
}
