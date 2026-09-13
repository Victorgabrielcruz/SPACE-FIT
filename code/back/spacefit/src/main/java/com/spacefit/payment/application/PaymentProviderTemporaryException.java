package com.spacefit.payment.application;

/** A technical failure that must be retried; it is never a commercial rejection. */
public final class PaymentProviderTemporaryException extends RuntimeException {
	public PaymentProviderTemporaryException() {
		super("Temporary payment provider failure");
	}
}
