package com.spacefit.payment.application;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;

import java.time.Instant;
import java.util.UUID;

public record PaymentAdminFilter(PaymentStatus status, PaymentProviderType provider,
		PaymentReferenceType referenceType, UUID referenceId, Instant createdFrom, Instant createdTo) {
	public PaymentAdminFilter {
		if (createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo)) {
			throw new IllegalArgumentException("createdFrom must not be after createdTo");
		}
	}
}
