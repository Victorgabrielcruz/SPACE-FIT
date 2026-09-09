package com.spacefit.catalog;

import java.util.UUID;

/** Public category projection for storefront composition. */
public record StorefrontCategoryView(UUID id, String name, String publicPath, String imageUrl,
		String imageAlt, UUID parentId, int position) {

	public StorefrontCategoryView(UUID id, String name, String publicPath, String imageUrl,
			String imageAlt) {
		this(id, name, publicPath, imageUrl, imageAlt, null, 0);
	}

	public StorefrontCategoryView(UUID id, String name, String publicPath, String imageUrl) {
		this(id, name, publicPath, imageUrl, null, null, 0);
	}
}
