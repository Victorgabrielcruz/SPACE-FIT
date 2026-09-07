package com.spacefit.cart.application;

import java.util.UUID;

public final class CartNotFoundException extends CartApplicationException {

	public CartNotFoundException(UUID cartId) {
		super("Cart was not found: " + cartId);
	}
}
