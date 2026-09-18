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

public record PaymentApprovedEvent(UUID eventId, UUID correlationId, UUID paymentId,
		PaymentReferenceType referenceType, UUID referenceId, PaymentProviderType provider,
		BigDecimal amount, String currency, String externalPaymentId, Instant occurredAt,
		String eventType, int version) implements PaymentEvent {
	public static final String EVENT_TYPE = "PaymentApproved";
	public static final int VERSION = 1;

	public PaymentApprovedEvent {
		Objects.requireNonNull(eventId);
		Objects.requireNonNull(correlationId);
		Objects.requireNonNull(paymentId);
		Objects.requireNonNull(referenceType);
		Objects.requireNonNull(referenceId);
		Objects.requireNonNull(provider);
		amount = new PaymentAmount(amount).value();
		if (!PaymentAmount.CURRENCY.equals(currency)) throw new IllegalArgumentException("Currency must be BRL");
		if (externalPaymentId != null && (externalPaymentId.isBlank() || externalPaymentId.length() > 128)) {
			throw new IllegalArgumentException("External payment id is invalid");
		}
		Objects.requireNonNull(occurredAt);
		if (!EVENT_TYPE.equals(eventType) || version != VERSION) {
			throw new IllegalArgumentException("Unsupported PaymentApproved event version");
		}
	}

	public static PaymentApprovedEvent from(Payment payment, String externalPaymentId,
			UUID eventId, UUID correlationId) {
		if (payment.status() != PaymentStatus.APPROVED) throw new IllegalArgumentException("Payment must be approved");
		return new PaymentApprovedEvent(eventId, correlationId, payment.id(), payment.referenceType(),
				payment.referenceId(), payment.provider(), payment.amount(), payment.currency(),
				externalPaymentId, payment.updatedAt(), EVENT_TYPE, VERSION);
	}
}
