package com.spacefit.catalog;

import java.util.Objects;
import java.util.UUID;

/** Quantity requested from Catalog by another business module. */
public record CatalogItemRequest(UUID productVariantId, long quantity) {

	public CatalogItemRequest {
		Objects.requireNonNull(productVariantId, "Catalog item variant id is required");
		if (quantity <= 0) {
			throw new IllegalArgumentException("Catalog item quantity must be positive");
		}
	}
}
