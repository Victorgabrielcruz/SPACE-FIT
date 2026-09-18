package com.spacefit.payment;

import com.spacefit.payment.domain.payment.PaymentMethod;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Explicit allowlist for the external Outbox message; never include provider input here. */
public record PaymentAttemptRequestedPayload(UUID attemptId, UUID paymentId,
		PaymentProviderType provider, PaymentMethod method, Instant requestedAt) {
	public PaymentAttemptRequestedPayload {
		Objects.requireNonNull(attemptId);
		Objects.requireNonNull(paymentId);
		Objects.requireNonNull(provider);
		Objects.requireNonNull(method);
		Objects.requireNonNull(requestedAt);
	}
}
