package com.spacefit.customer.application;

import java.util.UUID;

public final class CustomerAlreadyExistsException extends CustomerApplicationException {

	public CustomerAlreadyExistsException(UUID userId) {
		super("A different customer profile already exists for user: " + userId);
	}
}
