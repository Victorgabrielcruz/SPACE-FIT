package com.spacefit.catalog.application;

public abstract class CatalogApplicationException extends RuntimeException {

	protected CatalogApplicationException(String message) {
		super(message);
	}
}
