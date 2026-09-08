package com.spacefit.catalog.application.model;

import java.util.UUID;

public record ProductSearchCriteria(String query, UUID categoryId, Boolean active, Boolean featured,
		ProductSortField sortBy, SortDirection sortDirection) {

	public ProductSearchCriteria(String query, UUID categoryId, Boolean active, Boolean featured) {
		this(query, categoryId, active, featured, ProductSortField.CREATED_AT, SortDirection.DESC);
	}

	public ProductSearchCriteria {
		sortBy = sortBy == null ? ProductSortField.CREATED_AT : sortBy;
		sortDirection = sortDirection == null ? SortDirection.DESC : sortDirection;
	}
}
