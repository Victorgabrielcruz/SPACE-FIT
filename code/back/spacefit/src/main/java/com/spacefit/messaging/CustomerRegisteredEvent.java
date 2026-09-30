package com.spacefit.messaging;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Internal durable outcome for a registration obligation identified by userId. */
public record CustomerRegisteredEvent(UUID eventId, UUID correlationId, UUID userId,
		UUID customerId, Instant occurredAt) {
	public CustomerRegisteredEvent {
		Objects.requireNonNull(eventId);
		Objects.requireNonNull(correlationId);
		Objects.requireNonNull(userId);
		Objects.requireNonNull(customerId);
		Objects.requireNonNull(occurredAt);
	}
}
