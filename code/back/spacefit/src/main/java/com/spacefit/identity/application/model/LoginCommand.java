package com.spacefit.identity.application.model;

import java.util.Objects;
import java.util.UUID;

public record LoginCommand(String email, PasswordInput password, UUID correlationId) {

	public LoginCommand {
		password = Objects.requireNonNull(password, "Password is required");
		correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
	}
}
