package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.DomainValidationException;

/** Indica que uma quantidade está fora dos limites aceitos pelo carrinho. */
public final class InvalidCartQuantityException extends DomainValidationException {

	/** @param message descrição do valor ou limite inválido */
	public InvalidCartQuantityException(String message) {
		super(message);
	}
}
