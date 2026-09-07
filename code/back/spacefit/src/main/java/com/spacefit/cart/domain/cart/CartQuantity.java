package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.DomainValidationException;

public record CartQuantity(int value, int limit) {

	public CartQuantity {
		if (limit <= 0) {
			throw new DomainValidationException("Cart quantity limit must be positive");
		}
		if (value <= 0) {
			throw new InvalidCartQuantityException("Cart quantity must be positive");
		}
		if (value > limit) {
			throw new InvalidCartQuantityException("Cart quantity cannot exceed " + limit);
		}
	}

	public static CartQuantity of(int value, int limit) {
		return new CartQuantity(value, limit);
	}

	public CartQuantity plus(CartQuantity increment) {
		if (increment == null) {
			throw new DomainValidationException("Cart quantity increment is required");
		}
		try {
			return new CartQuantity(Math.addExact(value, increment.value), increment.limit);
		} catch (ArithmeticException exception) {
			throw new InvalidCartQuantityException("Cart quantity exceeds the supported range");
		}
	}
}
