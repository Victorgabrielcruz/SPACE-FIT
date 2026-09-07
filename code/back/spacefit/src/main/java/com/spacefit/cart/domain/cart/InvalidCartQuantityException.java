package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.DomainValidationException;

public final class InvalidCartQuantityException extends DomainValidationException {

	public InvalidCartQuantityException(String message) {
		super(message);
	}
}
