package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.DomainValidationException;

public final class CartSelectionItemNotFoundException extends DomainValidationException {

	public CartSelectionItemNotFoundException() {
		super("Cart selection contains an item that is not available in the active cart");
	}
}
