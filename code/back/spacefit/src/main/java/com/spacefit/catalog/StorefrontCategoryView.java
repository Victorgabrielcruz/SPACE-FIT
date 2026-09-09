package com.spacefit.catalog;

import java.util.UUID;

/** Public category projection for storefront composition. */
public record StorefrontCategoryView(UUID id, String name, String publicPath, String imageUrl) {}
