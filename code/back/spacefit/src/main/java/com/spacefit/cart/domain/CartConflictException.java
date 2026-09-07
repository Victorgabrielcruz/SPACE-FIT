package com.spacefit.cart.domain;

public abstract class CartConflictException extends CartDomainException {

	protected CartConflictException(String message) {
		super(message);
	}
}
