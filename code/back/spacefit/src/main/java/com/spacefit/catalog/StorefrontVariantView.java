package com.spacefit.catalog;

import java.math.BigDecimal;
import java.util.UUID;

/** Sellable-facing variant projection. Cost and stock internals are intentionally absent. */
public record StorefrontVariantView(UUID id, String sku, String color, String size,
		String barcode, BigDecimal price) {}
