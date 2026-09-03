package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.CatalogConflictException;

public final class InsufficientStockException extends CatalogConflictException {

	public InsufficientStockException() {
		super("Insufficient available stock");
	}
}
