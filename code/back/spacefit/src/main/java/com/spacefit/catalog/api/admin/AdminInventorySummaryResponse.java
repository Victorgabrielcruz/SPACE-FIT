package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.InventorySummaryView;

public record AdminInventorySummaryResponse(long physicalQuantity, long reservedQuantity,
		long totalVariants, long lowStockVariants, long outOfStockVariants) {
	static AdminInventorySummaryResponse from(InventorySummaryView view) {
		return new AdminInventorySummaryResponse(view.physicalQuantity(), view.reservedQuantity(),
				view.totalVariants(), view.lowStockVariants(), view.outOfStockVariants());
	}
}
