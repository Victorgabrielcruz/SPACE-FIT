package com.spacefit.payment.events;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.domain.payment.Payment;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** A pending Payment was closed without a provider approval. */
public record PaymentCancelledEvent(UUID eventId, UUID correlationId, UUID paymentId,
		PaymentReferenceType referenceType, UUID referenceId, PaymentProviderType provider,
		Instant occurredAt, String eventType, int version) implements PaymentEvent {
	public static final String EVENT_TYPE = "PaymentCancelled";
	public static final int VERSION = 1;

	public PaymentCancelledEvent {
		Objects.requireNonNull(eventId);
		Objects.requireNonNull(correlationId);
		Objects.requireNonNull(paymentId);
		Objects.requireNonNull(referenceType);
		Objects.requireNonNull(referenceId);
		Objects.requireNonNull(provider);
		Objects.requireNonNull(occurredAt);
		if (!EVENT_TYPE.equals(eventType) || version != VERSION) {
			throw new IllegalArgumentException("Unsupported PaymentCancelled event version");
		}
	}

	public static PaymentCancelledEvent from(Payment payment, UUID eventId, UUID correlationId) {
		if (payment.status() != PaymentStatus.CANCELLED) {
			throw new IllegalArgumentException("Payment must be cancelled");
		}
		return new PaymentCancelledEvent(eventId, correlationId, payment.id(), payment.referenceType(),
				payment.referenceId(), payment.provider(), payment.updatedAt(), EVENT_TYPE, VERSION);
	}
}
