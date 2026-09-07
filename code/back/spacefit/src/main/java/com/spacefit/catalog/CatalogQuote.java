package com.spacefit.catalog;

import java.math.BigDecimal;
import java.util.UUID;

/** Price and availability contract for Cart and Order. Cost is deliberately absent. */
public record CatalogQuote(UUID productId, UUID productVariantId, String productName, String sku,
		String imageUrl, BigDecimal unitPrice, long requestedQuantity, long availableQuantity,
		boolean sellable) {}
