package com.spacefit.catalog.domain;

public abstract class CatalogDomainException extends RuntimeException {

	protected CatalogDomainException(String message) {
		super(message);
	}
}
