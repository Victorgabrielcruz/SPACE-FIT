package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.CartConflictException;

import java.util.UUID;

public final class CartNotActiveException extends CartConflictException {

	public CartNotActiveException(UUID cartId) {
		super("Cart is not active: " + cartId);
	}
}
