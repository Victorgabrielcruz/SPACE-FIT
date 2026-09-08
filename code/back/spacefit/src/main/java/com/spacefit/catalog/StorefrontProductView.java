package com.spacefit.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Public product projection without persistence or administrative state. */
public record StorefrontProductView(UUID id, UUID categoryId, String name, String description,
		String brand, BigDecimal price, BigDecimal promotionalPrice, boolean featured,
		List<String> tags, List<StorefrontVariantView> variants, List<StorefrontImageView> images) {

	public StorefrontProductView {
		tags = List.copyOf(tags);
		variants = List.copyOf(variants);
		images = List.copyOf(images);
	}
}
