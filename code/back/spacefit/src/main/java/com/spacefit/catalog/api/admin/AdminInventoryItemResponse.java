package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.InventoryItemView;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AdminInventoryItemResponse(UUID stockId, UUID productId, String productName,
		UUID categoryId, String categoryName, boolean productActive, BigDecimal productPrice,
		BigDecimal promotionalPrice, UUID variantId, String sku, String color, String size,
		String barcode, boolean variantActive, BigDecimal variantPrice, String imageUrl,
		long quantity, long reservedQuantity, long availableQuantity, long minimumStock,
		boolean lowStock, Instant updatedAt, Instant lastMovementAt) {
	static AdminInventoryItemResponse from(InventoryItemView view) {
		return new AdminInventoryItemResponse(view.stockId(), view.productId(), view.productName(),
				view.categoryId(), view.categoryName(), view.productActive(), view.productPrice(),
				view.promotionalPrice(), view.variantId(), view.sku(), view.color(), view.size(),
				view.barcode(), view.variantActive(), view.variantPrice(), view.imageUrl(), view.quantity(),
				view.reservedQuantity(), view.availableQuantity(), view.minimumStock(), view.lowStock(),
				view.updatedAt(), view.lastMovementAt());
	}
}
