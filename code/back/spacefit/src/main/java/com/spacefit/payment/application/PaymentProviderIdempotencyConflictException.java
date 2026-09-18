package com.spacefit.payment.application;

/** The same provider idempotency key was reused for a different payment instruction. */
public final class PaymentProviderIdempotencyConflictException extends RuntimeException {
	public PaymentProviderIdempotencyConflictException() {
		super("Provider idempotency key was reused with different payment data");
	}
}
