package com.spacefit.messaging;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Internal durable registration request. The user id identifies the business obligation. */
public record CustomerRegistrationRequestedEvent(UUID eventId, UUID correlationId, UUID userId,
		String fullName, String phone, Instant occurredAt) {
	public CustomerRegistrationRequestedEvent {
		Objects.requireNonNull(eventId);
		Objects.requireNonNull(correlationId);
		Objects.requireNonNull(userId);
		Objects.requireNonNull(fullName);
		Objects.requireNonNull(occurredAt);
	}
}
