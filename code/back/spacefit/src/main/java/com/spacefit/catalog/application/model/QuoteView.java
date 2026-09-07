package com.spacefit.catalog.application.model;

import java.math.BigDecimal;
import java.util.UUID;

public record QuoteView(UUID productId, UUID productVariantId, String productName, String sku,
		String imageUrl, BigDecimal unitPrice, BigDecimal unitCost, long requestedQuantity,
		long availableQuantity, boolean sellable) {}
