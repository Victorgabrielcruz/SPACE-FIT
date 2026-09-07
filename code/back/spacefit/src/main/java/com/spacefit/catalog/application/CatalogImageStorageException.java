package com.spacefit.catalog.application;

public final class CatalogImageStorageException extends CatalogApplicationException {

	public CatalogImageStorageException(String message, Throwable cause) {
		super(message);
		initCause(cause);
	}
}
