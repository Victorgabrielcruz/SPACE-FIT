package com.spacefit.payment.events;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentFailureCode;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record PaymentRejectedEvent(UUID eventId, UUID correlationId, UUID paymentId,
		PaymentReferenceType referenceType, UUID referenceId, PaymentProviderType provider,
		PaymentFailureCode reasonCode, Instant occurredAt,
		String eventType, int version) implements PaymentEvent {
	public static final String EVENT_TYPE = "PaymentRejected";
	public static final int VERSION = 1;

	public PaymentRejectedEvent {
		Objects.requireNonNull(eventId);
		Objects.requireNonNull(correlationId);
		Objects.requireNonNull(paymentId);
		Objects.requireNonNull(referenceType);
		Objects.requireNonNull(referenceId);
		Objects.requireNonNull(provider);
		Objects.requireNonNull(reasonCode);
		Objects.requireNonNull(occurredAt);
		if (!EVENT_TYPE.equals(eventType) || version != VERSION) {
			throw new IllegalArgumentException("Unsupported PaymentRejected event version");
		}
	}

	public static PaymentRejectedEvent from(Payment payment, UUID eventId, UUID correlationId) {
		if (payment.status() != PaymentStatus.REJECTED) throw new IllegalArgumentException("Payment must be rejected");
		return new PaymentRejectedEvent(eventId, correlationId, payment.id(), payment.referenceType(),
				payment.referenceId(), payment.provider(), payment.failureCode(), payment.updatedAt(),
				EVENT_TYPE, VERSION);
	}
}
