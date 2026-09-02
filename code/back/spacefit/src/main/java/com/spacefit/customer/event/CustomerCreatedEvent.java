package com.spacefit.customer.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Version 1 of the CustomerCreated application event.
 *
 * <p>The payload intentionally excludes name, phone and address data.</p>
 */
public record CustomerCreatedEvent(
		UUID eventId,
		String eventType,
		Instant occurredAt,
		UUID correlationId,
		UUID aggregateId,
		int version,
		CustomerCreatedPayload payload) implements CustomerEvent {

	public static final String EVENT_TYPE = "CustomerCreated";
	public static final int SCHEMA_VERSION = 1;

	public CustomerCreatedEvent {
		eventId = Objects.requireNonNull(eventId, "Event id is required");
		eventType = Objects.requireNonNull(eventType, "Event type is required");
		occurredAt = Objects.requireNonNull(occurredAt, "Event timestamp is required");
		correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
		aggregateId = Objects.requireNonNull(aggregateId, "Aggregate id is required");
		payload = Objects.requireNonNull(payload, "CustomerCreated payload is required");
		if (!EVENT_TYPE.equals(eventType)) {
			throw new IllegalArgumentException("CustomerCreated event type must be " + EVENT_TYPE);
		}
		if (version != SCHEMA_VERSION) {
			throw new IllegalArgumentException("CustomerCreated schema version must be " + SCHEMA_VERSION);
		}
		if (!aggregateId.equals(payload.customerId())) {
			throw new IllegalArgumentException("Aggregate id must match the payload customer id");
		}
		if (!occurredAt.equals(payload.createdAt())) {
			throw new IllegalArgumentException("Event timestamp must match the customer creation timestamp");
		}
	}

	public static CustomerCreatedEvent create(UUID eventId, UUID correlationId,
			UUID customerId, UUID userId, Instant createdAt) {
		return new CustomerCreatedEvent(eventId, EVENT_TYPE, createdAt, correlationId, customerId,
				SCHEMA_VERSION, new CustomerCreatedPayload(customerId, userId, createdAt));
	}
}
