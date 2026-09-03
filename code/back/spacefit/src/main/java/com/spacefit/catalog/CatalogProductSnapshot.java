package com.spacefit.catalog;

import java.util.List;
import java.util.UUID;

/** Product projection exposed to synchronous module consumers. */
public record CatalogProductSnapshot(UUID id, UUID categoryId, String name, String brand,
		boolean active, List<CatalogVariantSnapshot> variants) {

	public CatalogProductSnapshot {
		variants = List.copyOf(variants);
	}
}
