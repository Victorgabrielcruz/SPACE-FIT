package com.spacefit.catalog;

import java.time.Instant;

/** Public Catalog boundary for storefront composition. */
public interface CatalogStorefrontApi {

	NewArrivalsView getNewArrivals(int limit, Instant referenceTime);
}
