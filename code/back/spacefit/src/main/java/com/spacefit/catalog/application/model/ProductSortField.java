package com.spacefit.catalog.application.model;

public enum ProductSortField {
	CREATED_AT("createdAt"),
	UPDATED_AT("updatedAt"),
	NAME("name"),
	PRICE("price");

	private final String property;

	ProductSortField(String property) {
		this.property = property;
	}

	public String property() {
		return property;
	}
}
