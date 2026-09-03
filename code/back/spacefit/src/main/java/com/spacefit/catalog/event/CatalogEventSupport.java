package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

final class CatalogEventSupport {
	private CatalogEventSupport() {}

	static void validate(UUID eventId, String eventType, Instant occurredAt, UUID correlationId,
			UUID aggregateId, int version, Object payload, String expectedType,
			UUID payloadAggregateId) {
		Objects.requireNonNull(eventId, "Event id is required");
		Objects.requireNonNull(occurredAt, "Event timestamp is required");
		Objects.requireNonNull(correlationId, "Correlation id is required");
		Objects.requireNonNull(aggregateId, "Aggregate id is required");
		Objects.requireNonNull(payload, "Event payload is required");
		if (!expectedType.equals(eventType)) {
			throw new IllegalArgumentException("Event type must be " + expectedType);
		}
		if (version != 1) {
			throw new IllegalArgumentException(expectedType + " schema version must be 1");
		}
		if (!aggregateId.equals(payloadAggregateId)) {
			throw new IllegalArgumentException("Aggregate id must match the payload aggregate id");
		}
	}

	static UUID required(UUID value, String message) {
		return Objects.requireNonNull(value, message);
	}

	static Instant required(Instant value, String message) {
		return Objects.requireNonNull(value, message);
	}
}
