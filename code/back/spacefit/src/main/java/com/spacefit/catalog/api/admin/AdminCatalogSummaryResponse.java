package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.CatalogSummaryView;

import java.math.BigDecimal;

public record AdminCatalogSummaryResponse(long totalProducts, long activeProducts,
		long featuredProducts, long totalVariants, BigDecimal averagePrice, long newThisMonth) {

	static AdminCatalogSummaryResponse from(CatalogSummaryView view) {
		return new AdminCatalogSummaryResponse(view.totalProducts(), view.activeProducts(),
				view.featuredProducts(), view.totalVariants(), view.averagePrice(), view.newThisMonth());
	}
}
