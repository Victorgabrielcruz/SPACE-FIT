package com.spacefit.cart.application;

import java.util.UUID;

/** Indica ausência de carrinho ativo para o cliente informado. */
public final class ActiveCartNotFoundException extends CartApplicationException {

	/** @param customerId cliente sem carrinho ativo */
	public ActiveCartNotFoundException(UUID customerId) {
		super("Active cart was not found for customer: " + customerId);
	}
}
