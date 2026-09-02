package com.spacefit.customer;

import java.util.Objects;
import java.util.UUID;

public record CustomerRegistrationCommand(UUID userId, String fullName, String phone, UUID correlationId) {

	public CustomerRegistrationCommand {
		userId = Objects.requireNonNull(userId, "User id is required");
		fullName = Objects.requireNonNull(fullName, "Full name is required");
		correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
	}
}
