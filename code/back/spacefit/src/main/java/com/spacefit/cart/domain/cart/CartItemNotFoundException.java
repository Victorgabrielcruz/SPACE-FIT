package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.CartDomainException;

import java.util.UUID;

/** Indica que o item solicitado não pertence ao carrinho consultado. */
public final class CartItemNotFoundException extends CartDomainException {

	/** @param itemId identificador não encontrado */
	public CartItemNotFoundException(UUID itemId) {
		super("Cart item was not found: " + itemId);
	}
}
