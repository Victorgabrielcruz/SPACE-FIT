package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.CartConflictException;

import java.util.UUID;

/** Indica tentativa de alterar um carrinho que já foi convertido. */
public final class CartNotActiveException extends CartConflictException {

	/** @param cartId carrinho que não está ativo */
	public CartNotActiveException(UUID cartId) {
		super("Cart is not active: " + cartId);
	}
}
