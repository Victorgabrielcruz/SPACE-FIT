package com.spacefit.cart.application;

import java.util.UUID;

/** Indica que outra transação alterou ou criou estado conflitante do carrinho. */
public final class CartConcurrentUpdateException extends CartApplicationException {

	/**
	 * @param cartId carrinho conflitante
	 * @param expectedVersion versão que o chamador leu
	 * @param actualVersion versão encontrada
	 */
	public CartConcurrentUpdateException(UUID cartId, long expectedVersion, long actualVersion) {
		super("Cart " + cartId + " version mismatch: expected " + expectedVersion
				+ " but was " + actualVersion);
	}

	/**
	 * @param cartId carrinho conflitante
	 * @param cause falha original da persistência
	 */
	public CartConcurrentUpdateException(UUID cartId, Throwable cause) {
		super("Cart " + cartId + " has a concurrent persistence conflict", cause);
	}
}
