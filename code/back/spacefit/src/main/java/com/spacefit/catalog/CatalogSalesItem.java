package com.spacefit.catalog;

import java.math.BigDecimal;
import java.util.UUID;

/** Operational POS projection. Unit cost is intentionally exclusive to the Sales boundary. */
public record CatalogSalesItem(UUID productId, UUID productVariantId, String productName,
		String sku, String color, String size, BigDecimal unitPrice, BigDecimal unitCost,
		long availableQuantity, boolean sellable) {}
