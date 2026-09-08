package com.spacefit.catalog.application.port;

import com.spacefit.catalog.StorefrontProductView;

import java.time.Instant;
import java.util.List;

public interface NewArrivalsRepository {

	List<StorefrontProductView> findSellableProducts(Instant createdFrom, Instant referenceTime, int limit);
}
