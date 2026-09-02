package com.spacefit.customer.application;

public final class UnauthenticatedCustomerException extends CustomerApplicationException {

	public UnauthenticatedCustomerException() {
		super("Authentication is required");
	}
}
