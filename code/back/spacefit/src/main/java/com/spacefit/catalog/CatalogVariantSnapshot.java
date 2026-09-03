package com.spacefit.catalog;

import java.math.BigDecimal;
import java.util.UUID;

/** Stable variant projection without internal cost or persistence state. */
public record CatalogVariantSnapshot(UUID id, String sku, String color, String size,
		String barcode, BigDecimal unitPrice, boolean active) {}
