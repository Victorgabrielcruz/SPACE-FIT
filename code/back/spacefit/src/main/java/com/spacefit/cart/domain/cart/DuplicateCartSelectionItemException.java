package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.DomainValidationException;

public final class DuplicateCartSelectionItemException extends DomainValidationException {

	public DuplicateCartSelectionItemException() {
		super("Cart selection cannot contain duplicate item ids");
	}
}
