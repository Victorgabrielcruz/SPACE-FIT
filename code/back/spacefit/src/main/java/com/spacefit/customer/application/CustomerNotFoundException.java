package com.spacefit.customer.application;

import java.util.UUID;

public final class CustomerNotFoundException extends CustomerApplicationException {

	public CustomerNotFoundException(UUID customerId) {
		super("Customer not found: " + customerId);
	}

	public static CustomerNotFoundException forCurrentUser() {
		return new CustomerNotFoundException("Customer profile was not found for the current user");
	}

	private CustomerNotFoundException(String message) {
		super(message);
	}
}
