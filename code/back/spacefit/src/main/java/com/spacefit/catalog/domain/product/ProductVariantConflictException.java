package com.spacefit.catalog.domain.product;

import com.spacefit.catalog.domain.CatalogConflictException;

public final class ProductVariantConflictException extends CatalogConflictException {

	public ProductVariantConflictException(String message) {
		super(message);
	}
}
