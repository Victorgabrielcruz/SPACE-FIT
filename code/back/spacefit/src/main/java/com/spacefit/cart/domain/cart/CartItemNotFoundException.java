package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.CartDomainException;

import java.util.UUID;

public final class CartItemNotFoundException extends CartDomainException {

	public CartItemNotFoundException(UUID itemId) {
		super("Cart item was not found: " + itemId);
	}
}
