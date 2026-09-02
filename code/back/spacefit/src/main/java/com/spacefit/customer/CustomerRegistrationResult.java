package com.spacefit.customer;

import java.util.Objects;
import java.util.UUID;

public record CustomerRegistrationResult(UUID customerId, UUID userId) {

	public CustomerRegistrationResult {
		customerId = Objects.requireNonNull(customerId, "Customer id is required");
		userId = Objects.requireNonNull(userId, "User id is required");
	}
}
