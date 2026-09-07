package com.spacefit.cart.application;

public abstract class CartApplicationException extends RuntimeException {

	protected CartApplicationException(String message) {
		super(message);
	}

	protected CartApplicationException(String message, Throwable cause) {
		super(message, cause);
	}
}
