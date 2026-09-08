package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.DomainValidationException;

public final class EmptyCartSelectionException extends DomainValidationException {

	public EmptyCartSelectionException() {
		super("Cart selection cannot be empty");
	}
}
