package com.spacefit.cart.application;

import java.util.UUID;

public final class CartConcurrentUpdateException extends CartApplicationException {

	public CartConcurrentUpdateException(UUID cartId, long expectedVersion, long actualVersion) {
		super("Cart " + cartId + " version mismatch: expected " + expectedVersion
				+ " but was " + actualVersion);
	}

	public CartConcurrentUpdateException(UUID cartId, Throwable cause) {
		super("Cart " + cartId + " has a concurrent persistence conflict", cause);
	}
}
