package com.spacefit.catalog.application.model;

import java.util.UUID;

public record InventorySearchCriteria(String query, UUID categoryId, InventoryStatus status,
		InventorySort sort) {
	public InventorySearchCriteria {
		status = status == null ? InventoryStatus.ALL : status;
		sort = sort == null ? InventorySort.NAME_ASC : sort;
	}
}
