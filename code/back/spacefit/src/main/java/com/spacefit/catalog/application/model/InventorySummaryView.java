package com.spacefit.catalog.application.model;

public record InventorySummaryView(long physicalQuantity, long reservedQuantity, long totalVariants,
		long lowStockVariants, long outOfStockVariants) {}
