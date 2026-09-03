package com.spacefit.catalog;

import java.math.BigDecimal;
import java.util.UUID;

/** Checkout quote with the historical cost snapshot, exposed only on the Order-facing boundary. */
public record CatalogOrderQuote(UUID productId, UUID productVariantId, String productName, String sku,
		BigDecimal unitPrice, BigDecimal unitCost, long requestedQuantity,
		long availableQuantity, boolean sellable) {}
