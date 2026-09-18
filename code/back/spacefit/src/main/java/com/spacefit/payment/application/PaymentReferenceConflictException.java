package com.spacefit.payment.application;

import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.domain.PaymentDomainException;

import java.util.UUID;

/** A requested reference conflicts with the Payment already stored for it. */
public final class PaymentReferenceConflictException extends PaymentDomainException {
	public PaymentReferenceConflictException(PaymentReferenceType type, UUID referenceId) {
		super("Payment reference conflict: " + type + "/" + referenceId);
	}
}
