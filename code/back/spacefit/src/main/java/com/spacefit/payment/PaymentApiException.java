package com.spacefit.payment;

/** Public classification of Payment business-rule failures. */
public abstract class PaymentApiException extends RuntimeException {
	protected PaymentApiException(String message) { super(message); }
	public boolean invalidInput() { return false; }
}
