package com.spacefit.catalog;

import java.util.UUID;

/** Current stock projection used by Reporting; no mutation capability is exposed. */
public record CatalogStockSnapshot(UUID productVariantId, long quantity, long reservedQuantity,
		long availableQuantity, long minimumStock, boolean lowStock) {}
