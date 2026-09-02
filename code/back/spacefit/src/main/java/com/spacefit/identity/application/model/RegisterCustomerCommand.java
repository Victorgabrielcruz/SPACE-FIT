package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.DomainValidationException;

import java.util.Objects;
import java.util.UUID;

public record RegisterCustomerCommand(String email, PasswordInput password, String fullName,
		String phone, UUID correlationId) {

	public RegisterCustomerCommand {
		password = Objects.requireNonNull(password, "Password is required");
		correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
		if (fullName == null || fullName.isBlank()) {
			throw new DomainValidationException("Full name is required");
		}
		fullName = fullName.trim();
		if (fullName.length() < 2 || fullName.length() > 160) {
			throw new DomainValidationException("Full name must contain between 2 and 160 characters");
		}
		phone = phone == null || phone.isBlank() ? null : phone.trim();
	}
}
