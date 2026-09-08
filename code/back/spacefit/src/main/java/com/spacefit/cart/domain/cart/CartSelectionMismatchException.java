package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.CartConflictException;

import java.util.UUID;

public final class CartSelectionMismatchException extends CartConflictException {

	public CartSelectionMismatchException(UUID cartId) {
		super("Cart " + cartId + " was already converted with a different item selection");
	}
}
