package com.spacefit.catalog.application.model;

public record CategoryProductCount(long total, long active) {
	public static final CategoryProductCount ZERO = new CategoryProductCount(0, 0);

	public CategoryProductCount {
		if (total < 0 || active < 0 || active > total) {
			throw new IllegalArgumentException("Invalid category product counts");
		}
	}
}
