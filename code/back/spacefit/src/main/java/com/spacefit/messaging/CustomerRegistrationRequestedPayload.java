package com.spacefit.messaging;

import java.util.Objects;
import java.util.UUID;

public record CustomerRegistrationRequestedPayload(UUID userId, String fullName, String phone) {

	public CustomerRegistrationRequestedPayload {
		userId = Objects.requireNonNull(userId, "User id is required");
		fullName = Objects.requireNonNull(fullName, "Full name is required");
	}
}
