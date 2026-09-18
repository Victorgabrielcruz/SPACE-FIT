package com.spacefit.payment.events;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;

import java.time.Instant;
import java.util.UUID;

/** Metadata shared by versioned, internal Payment facts. */
public sealed interface PaymentEvent permits PaymentCreatedEvent, PaymentApprovedEvent, PaymentRejectedEvent, PaymentCancelledEvent {
	UUID eventId();
	UUID correlationId();
	UUID paymentId();
	PaymentReferenceType referenceType();
	UUID referenceId();
	PaymentProviderType provider();
	Instant occurredAt();
	String eventType();
	int version();
}
