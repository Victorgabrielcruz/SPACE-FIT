package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.DomainValidationException;

/** Indica que o checkout foi solicitado sem nenhum item selecionado. */
public final class EmptyCartSelectionException extends DomainValidationException {

	/** Cria a falha de seleção vazia. */
	public EmptyCartSelectionException() {
		super("Cart selection cannot be empty");
	}
}
