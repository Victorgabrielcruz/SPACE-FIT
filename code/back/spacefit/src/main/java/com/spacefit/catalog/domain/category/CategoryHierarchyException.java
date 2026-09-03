package com.spacefit.catalog.domain.category;

import com.spacefit.catalog.domain.CatalogConflictException;

public final class CategoryHierarchyException extends CatalogConflictException {

	public CategoryHierarchyException(String message) {
		super(message);
	}
}
