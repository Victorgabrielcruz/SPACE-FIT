package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.DomainValidationException;

/** Indica que a seleção contém item ausente no carrinho ativo. */
public final class CartSelectionItemNotFoundException extends DomainValidationException {

	/** Cria a falha de item indisponível na seleção. */
	public CartSelectionItemNotFoundException() {
		super("Cart selection contains an item that is not available in the active cart");
	}
}
