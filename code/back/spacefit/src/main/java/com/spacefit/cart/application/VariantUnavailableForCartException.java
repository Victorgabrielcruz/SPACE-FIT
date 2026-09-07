package com.spacefit.cart.application;

import java.util.UUID;

public final class VariantUnavailableForCartException extends CartApplicationException {

	public VariantUnavailableForCartException(UUID productVariantId, int quantity) {
		super("Variant " + productVariantId + " is unavailable for cart quantity " + quantity);
	}
}
