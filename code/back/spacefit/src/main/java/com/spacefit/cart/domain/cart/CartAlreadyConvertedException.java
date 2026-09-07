package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.CartConflictException;

import java.util.UUID;

public final class CartAlreadyConvertedException extends CartConflictException {

	public CartAlreadyConvertedException(UUID cartId, UUID convertedOrderId) {
		super("Cart " + cartId + " was already converted to order " + convertedOrderId);
	}
}
