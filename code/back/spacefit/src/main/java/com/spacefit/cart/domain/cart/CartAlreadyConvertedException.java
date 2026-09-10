package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.CartConflictException;

import java.util.UUID;

/** Indica tentativa de converter novamente um carrinho para outro pedido. */
public final class CartAlreadyConvertedException extends CartConflictException {

	/**
	 * @param cartId carrinho já convertido
	 * @param convertedOrderId pedido que já recebeu o carrinho
	 */
	public CartAlreadyConvertedException(UUID cartId, UUID convertedOrderId) {
		super("Cart " + cartId + " was already converted to order " + convertedOrderId);
	}
}
