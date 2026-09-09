package com.spacefit.catalog.application.port;

import com.spacefit.catalog.StorefrontCategoryView;
import com.spacefit.catalog.StorefrontProductView;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface NewArrivalsRepository {

	List<StorefrontProductView> findSellableProducts(Instant createdFrom, Instant referenceTime, int limit);

	List<StorefrontProductView> findSellableProductsByIds(Collection<UUID> productIds, Instant referenceTime);

	List<StorefrontCategoryView> findPublicCategoriesByIds(Collection<UUID> categoryIds);

	List<StorefrontCategoryView> findPublicCategories();
}
