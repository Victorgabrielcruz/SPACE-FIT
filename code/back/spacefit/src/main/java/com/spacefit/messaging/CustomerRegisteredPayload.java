package com.spacefit.messaging;

import java.util.Objects;
import java.util.UUID;

public record CustomerRegisteredPayload(UUID userId, UUID customerId) {

	public CustomerRegisteredPayload {
		userId = Objects.requireNonNull(userId, "User id is required");
		customerId = Objects.requireNonNull(customerId, "Customer id is required");
	}
}
