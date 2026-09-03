package com.spacefit.messaging;

import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

public record EventEnvelope(UUID eventId, String eventType, int version, Instant occurredAt,
		UUID correlationId, UUID aggregateId, JsonNode payload) {

	private static final Pattern EVENT_TYPE = Pattern.compile("^[A-Za-z][A-Za-z0-9.-]{2,119}$");

	public EventEnvelope {
		eventId = Objects.requireNonNull(eventId, "Event id is required");
		eventType = Objects.requireNonNull(eventType, "Event type is required").trim();
		if (!EVENT_TYPE.matcher(eventType).matches()) {
			throw new IllegalArgumentException("Event type is invalid");
		}
		if (version < 1) {
			throw new IllegalArgumentException("Event version must be positive");
		}
		occurredAt = Objects.requireNonNull(occurredAt, "Occurred timestamp is required");
		correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
		aggregateId = Objects.requireNonNull(aggregateId, "Aggregate id is required");
		payload = Objects.requireNonNull(payload, "Event payload is required");
		if (!payload.isObject()) {
			throw new IllegalArgumentException("Event payload must be a JSON object");
		}
	}
}
