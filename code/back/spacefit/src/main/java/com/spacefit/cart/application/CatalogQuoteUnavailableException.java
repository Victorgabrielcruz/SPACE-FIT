package com.spacefit.cart.application;

/** Catalog could not provide a trustworthy current quote for the Cart. */
public final class CatalogQuoteUnavailableException extends CartApplicationException {

	public CatalogQuoteUnavailableException(Throwable cause) {
		super("Catalog quote is temporarily unavailable", cause);
	}
}
