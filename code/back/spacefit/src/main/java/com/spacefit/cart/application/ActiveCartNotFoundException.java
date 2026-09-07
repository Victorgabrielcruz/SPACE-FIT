package com.spacefit.cart.application;

import java.util.UUID;

public final class ActiveCartNotFoundException extends CartApplicationException {

	public ActiveCartNotFoundException(UUID customerId) {
		super("Active cart was not found for customer: " + customerId);
	}
}
