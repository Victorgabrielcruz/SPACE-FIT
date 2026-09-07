package com.spacefit.cart.domain;

public abstract class CartDomainException extends RuntimeException {

	protected CartDomainException(String message) {
		super(message);
	}
}
