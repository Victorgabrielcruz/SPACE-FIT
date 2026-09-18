package com.spacefit.payment.application;

import com.spacefit.payment.domain.PaymentDomainException;

import java.util.UUID;

public final class PaymentNotFoundException extends PaymentDomainException {
	public PaymentNotFoundException(UUID paymentId) {
		super("Payment not found: " + paymentId);
	}
}
