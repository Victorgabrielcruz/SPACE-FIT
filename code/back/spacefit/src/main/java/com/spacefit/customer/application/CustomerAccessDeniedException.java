package com.spacefit.customer.application;

public final class CustomerAccessDeniedException extends CustomerApplicationException {

	public CustomerAccessDeniedException() {
		super("The current user cannot perform this customer operation");
	}
}
