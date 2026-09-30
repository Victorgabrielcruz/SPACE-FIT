package com.spacefit.messaging;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Internal durable failure outcome; contains a code, never an exception or PII. */
public record CustomerRegistrationFailedEvent(UUID eventId, UUID correlationId, UUID userId,
		String reasonCode, Instant occurredAt) {
	public CustomerRegistrationFailedEvent {
		Objects.requireNonNull(eventId);
		Objects.requireNonNull(correlationId);
		Objects.requireNonNull(userId);
		Objects.requireNonNull(reasonCode);
		Objects.requireNonNull(occurredAt);
	}
}
