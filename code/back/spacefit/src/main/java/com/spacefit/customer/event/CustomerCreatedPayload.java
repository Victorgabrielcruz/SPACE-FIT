package com.spacefit.customer.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Minimal v1 payload for the creation of a Customer. */
public record CustomerCreatedPayload(UUID customerId, UUID userId, Instant createdAt) {

	public CustomerCreatedPayload {
		customerId = Objects.requireNonNull(customerId, "Customer id is required");
		userId = Objects.requireNonNull(userId, "User id is required");
		createdAt = Objects.requireNonNull(createdAt, "Customer creation timestamp is required");
	}
}
