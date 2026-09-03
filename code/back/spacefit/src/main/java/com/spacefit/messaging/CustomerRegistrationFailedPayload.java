package com.spacefit.messaging;

import java.util.Objects;
import java.util.UUID;

public record CustomerRegistrationFailedPayload(UUID userId, String reasonCode) {

	public CustomerRegistrationFailedPayload {
		userId = Objects.requireNonNull(userId, "User id is required");
		reasonCode = Objects.requireNonNull(reasonCode, "Reason code is required");
		if (!reasonCode.matches("^[A-Z][A-Z0-9_]{2,63}$")) {
			throw new IllegalArgumentException("Reason code is invalid");
		}
	}
}
