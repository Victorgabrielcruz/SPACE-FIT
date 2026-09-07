package com.spacefit.cart.application.model;

import java.math.BigDecimal;
import java.util.UUID;

public record CartItemView(UUID itemId, UUID productId, UUID productVariantId,
		String productName, String sku, String imageUrl, int quantity, BigDecimal unitPrice,
		BigDecimal lineTotal, long availableQuantity, boolean sellable) {}
