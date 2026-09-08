package com.spacefit.catalog.application.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record InventoryItemView(UUID stockId, UUID productId, String productName, UUID categoryId,
		String categoryName, boolean productActive, BigDecimal productPrice, BigDecimal promotionalPrice,
		UUID variantId, String sku, String color, String size, String barcode, boolean variantActive,
		BigDecimal variantPrice, String imageUrl, long quantity, long reservedQuantity,
		long availableQuantity, long minimumStock, boolean lowStock, Instant updatedAt,
		Instant lastMovementAt) {}
