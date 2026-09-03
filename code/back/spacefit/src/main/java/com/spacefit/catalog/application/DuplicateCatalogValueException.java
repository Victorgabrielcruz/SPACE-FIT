package com.spacefit.catalog.application;

public final class DuplicateCatalogValueException extends CatalogApplicationException {

	public DuplicateCatalogValueException(String field) {
		super("Catalog " + field + " is already registered");
	}
}
