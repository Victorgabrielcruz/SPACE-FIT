package com.spacefit.catalog.application;

import com.spacefit.catalog.CatalogStorefrontApi;
import com.spacefit.catalog.NewArrivalsSelectionWindow;
import com.spacefit.catalog.NewArrivalsView;
import com.spacefit.catalog.StorefrontProductView;
import com.spacefit.catalog.application.port.NewArrivalsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

@Service
public class NewArrivalsApplicationService implements CatalogStorefrontApi {

	public static final int MINIMUM_LIMIT = 1;
	public static final int MAXIMUM_LIMIT = 24;

	private final NewArrivalsRepository products;

	public NewArrivalsApplicationService(NewArrivalsRepository products) {
		this.products = products;
	}

	@Override
	@Transactional(readOnly = true)
	public NewArrivalsView getNewArrivals(int limit, Instant referenceTime) {
		validateLimit(limit);
		Instant now = Objects.requireNonNull(referenceTime, "New arrivals reference time is required");

		for (NewArrivalsSelectionWindow window : List.of(
				NewArrivalsSelectionWindow.LAST_7_DAYS,
				NewArrivalsSelectionWindow.LAST_30_DAYS,
				NewArrivalsSelectionWindow.LAST_90_DAYS)) {
			List<StorefrontProductView> selected = products.findSellableProducts(
					now.minus(days(window), ChronoUnit.DAYS), now, limit);
			if (!selected.isEmpty()) {
				return result(window, selected);
			}
		}

		return result(NewArrivalsSelectionWindow.LATEST,
				products.findSellableProducts(null, now, limit));
	}

	private static NewArrivalsView result(NewArrivalsSelectionWindow window,
			List<StorefrontProductView> products) {
		return new NewArrivalsView(window.title(), window, products);
	}

	private static long days(NewArrivalsSelectionWindow window) {
		return switch (window) {
			case LAST_7_DAYS -> 7;
			case LAST_30_DAYS -> 30;
			case LAST_90_DAYS -> 90;
			case LATEST -> throw new IllegalArgumentException("LATEST has no lower date boundary");
		};
	}

	private static void validateLimit(int limit) {
		if (limit < MINIMUM_LIMIT || limit > MAXIMUM_LIMIT) {
			throw new IllegalArgumentException("New arrivals limit must be between 1 and 24");
		}
	}
}
