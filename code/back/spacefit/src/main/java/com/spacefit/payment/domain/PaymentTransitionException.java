package com.spacefit.payment.domain;

/** A result conflicts with an already persisted terminal Payment state. */
public final class PaymentTransitionException extends PaymentDomainException {

	public PaymentTransitionException(String message) {
		super(message);
	}
}
