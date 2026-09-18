package com.spacefit.payment.domain;

/** Required field, money, timestamp or restored-state invariant was violated. */
public final class PaymentValidationException extends PaymentDomainException {

	public PaymentValidationException(String message) {
		super(message);
	}

	@Override
	public boolean invalidInput() { return true; }
}
