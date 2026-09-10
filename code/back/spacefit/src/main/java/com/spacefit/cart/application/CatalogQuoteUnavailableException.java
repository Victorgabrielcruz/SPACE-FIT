package com.spacefit.cart.application;

/** Indica que o Catalog não conseguiu fornecer uma cotação atual confiável. */
public final class CatalogQuoteUnavailableException extends CartApplicationException {

	/** @param cause falha recebida do Catalog */
	public CatalogQuoteUnavailableException(Throwable cause) {
		super("Catalog quote is temporarily unavailable", cause);
	}
}
