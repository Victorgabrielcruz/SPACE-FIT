package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.CartConflictException;

import java.util.UUID;

/** Indica que uma repetição de checkout não corresponde à seleção já convertida. */
public final class CartSelectionMismatchException extends CartConflictException {

	/** @param cartId carrinho cuja seleção divergiu */
	public CartSelectionMismatchException(UUID cartId) {
		super("Cart " + cartId + " was already converted with a different item selection");
	}
}
