package com.spacefit.catalog;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Public Catalog boundary for storefront composition. */
public interface CatalogStorefrontApi {

	NewArrivalsView getNewArrivals(int limit, Instant referenceTime);

	List<StorefrontProductView> getPublicProductsByIds(Collection<UUID> productIds, Instant referenceTime);

	List<StorefrontCategoryView> getPublicCategoriesByIds(Collection<UUID> categoryIds);

	List<StorefrontCategoryView> getPublicCategories();
}
