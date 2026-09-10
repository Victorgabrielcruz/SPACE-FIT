package com.spacefit.cart.application;

/** Indica que a resposta do Catalog viola o contrato esperado pelo Cart. */
public final class CatalogQuoteMismatchException extends CartApplicationException {

	/** @param message inconsistência encontrada na cotação */
	public CatalogQuoteMismatchException(String message) {
		super(message);
	}
}
