package com.spacefit.payment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Minimal immutable cross-module view; never includes entities or provider payloads. */
public record PaymentView(UUID paymentId, PaymentReferenceType referenceType, UUID referenceId,
		PaymentProviderType provider, PaymentStatus status, BigDecimal amount, String currency,
		String failureCode, Instant createdAt, Instant updatedAt, long version) {
}
