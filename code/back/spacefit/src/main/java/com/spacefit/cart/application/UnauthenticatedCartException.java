package com.spacefit.cart.application;

public final class UnauthenticatedCartException extends CartApplicationException {

	public UnauthenticatedCartException() {
		super("An authenticated customer session is required");
	}
}
