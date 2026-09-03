package com.spacefit.catalog.domain.category;

import com.spacefit.catalog.domain.CatalogConflictException;

public final class DuplicateCategoryNameException extends CatalogConflictException {

	public DuplicateCategoryNameException() {
		super("A category with the same name already exists under this parent");
	}
}
