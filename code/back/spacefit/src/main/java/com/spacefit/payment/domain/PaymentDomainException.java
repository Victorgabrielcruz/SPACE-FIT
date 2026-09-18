package com.spacefit.payment.domain;

import com.spacefit.payment.PaymentApiException;

/** Base type for Payment business-rule failures. */
public abstract class PaymentDomainException extends PaymentApiException {

	protected PaymentDomainException(String message) {
		super(message);
	}
}
