package com.spacefit.catalog.application;

import java.util.UUID;

public final class CatalogResourceNotFoundException extends CatalogApplicationException {

	public CatalogResourceNotFoundException(String resource, UUID id) {
		super(resource + " was not found: " + id);
	}

	public CatalogResourceNotFoundException(String resource, String key) {
		super(resource + " was not found: " + key);
	}
}
