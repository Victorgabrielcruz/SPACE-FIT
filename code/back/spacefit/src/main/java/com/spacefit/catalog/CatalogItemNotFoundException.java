package com.spacefit.catalog;

/** Public Catalog boundary failure for a requested item that cannot be quoted. */
public final class CatalogItemNotFoundException extends RuntimeException {

	public CatalogItemNotFoundException(String message) {
		super(message);
	}
}
