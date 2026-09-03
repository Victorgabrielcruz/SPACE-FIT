package com.spacefit.catalog.application.model;

import java.math.BigDecimal;
import java.util.UUID;

public record SalesItemView(UUID productId, UUID productVariantId, String productName,
		String sku, String color, String size, BigDecimal unitPrice, BigDecimal unitCost,
		long availableQuantity, boolean sellable) {}
