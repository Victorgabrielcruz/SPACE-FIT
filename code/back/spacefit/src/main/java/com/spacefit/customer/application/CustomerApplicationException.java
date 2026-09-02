package com.spacefit.customer.application;

public abstract class CustomerApplicationException extends RuntimeException {

	protected CustomerApplicationException(String message) {
		super(message);
	}
}
