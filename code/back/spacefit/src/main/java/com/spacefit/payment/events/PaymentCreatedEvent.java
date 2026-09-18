package com.spacefit.payment.events;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentAmount;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record PaymentCreatedEvent(UUID eventId, UUID correlationId, UUID paymentId,
		PaymentReferenceType referenceType, UUID referenceId, PaymentProviderType provider,
		BigDecimal amount, String currency, Instant occurredAt,
		String eventType, int version) implements PaymentEvent {
	public static final String EVENT_TYPE = "PaymentCreated";
	public static final int VERSION = 1;

	public PaymentCreatedEvent {
		Objects.requireNonNull(eventId);
		Objects.requireNonNull(correlationId);
		Objects.requireNonNull(paymentId);
		Objects.requireNonNull(referenceType);
		Objects.requireNonNull(referenceId);
		Objects.requireNonNull(provider);
		amount = new PaymentAmount(amount).value();
		if (!PaymentAmount.CURRENCY.equals(currency)) throw new IllegalArgumentException("Currency must be BRL");
		Objects.requireNonNull(occurredAt);
		if (!EVENT_TYPE.equals(eventType) || version != VERSION) {
			throw new IllegalArgumentException("Unsupported PaymentCreated event version");
		}
	}

	public static PaymentCreatedEvent from(Payment payment, UUID eventId, UUID correlationId) {
		if (payment.status() != PaymentStatus.PENDING) throw new IllegalArgumentException("Payment must be pending");
		return new PaymentCreatedEvent(eventId, correlationId, payment.id(), payment.referenceType(),
				payment.referenceId(), payment.provider(), payment.amount(), payment.currency(),
				payment.createdAt(), EVENT_TYPE, VERSION);
	}
}
