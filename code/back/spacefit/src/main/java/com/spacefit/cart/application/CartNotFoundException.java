package com.spacefit.cart.application;

import java.util.UUID;

/** Indica ausência do carrinho identificado. */
public final class CartNotFoundException extends CartApplicationException {

	/** @param cartId identificador não encontrado */
	public CartNotFoundException(UUID cartId) {
		super("Cart was not found: " + cartId);
	}
}
