package com.spacefit.payment.domain;

/** Base type for Payment business-rule failures. */
public abstract class PaymentDomainException extends RuntimeException {

	protected PaymentDomainException(String message) {
		super(message);
	}
}
