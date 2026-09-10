package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.DomainValidationException;

/** Indica que a seleção de checkout repete o identificador de um item. */
public final class DuplicateCartSelectionItemException extends DomainValidationException {

	/** Cria a falha de identificador duplicado. */
	public DuplicateCartSelectionItemException() {
		super("Cart selection cannot contain duplicate item ids");
	}
}
