package com.spacefit.catalog.application.model;

import java.math.BigDecimal;

public record CatalogSummaryView(long totalProducts, long activeProducts, long featuredProducts,
		long totalVariants, BigDecimal averagePrice, long newThisMonth) {

	public CatalogSummaryView {
		averagePrice = averagePrice == null ? BigDecimal.ZERO : averagePrice;
	}
}
