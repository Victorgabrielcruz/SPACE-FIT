package com.spacefit.cart.application;

import java.util.UUID;

/** Indica que o Catalog rejeitou a quantidade desejada de uma variante. */
public final class VariantUnavailableForCartException extends CartApplicationException {

	/**
	 * @param productVariantId variante indisponível
	 * @param quantity quantidade solicitada
	 */
	public VariantUnavailableForCartException(UUID productVariantId, int quantity) {
		super("Variant " + productVariantId + " is unavailable for cart quantity " + quantity);
	}
}
