package com.spacefit.identity.domain.user;

import com.spacefit.identity.domain.DomainValidationException;

public record PasswordHash(String value) {

	private static final int MAX_LENGTH = 255;

	public PasswordHash {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Password hash is required");
		}
		value = value.trim();
		if (value.length() > MAX_LENGTH) {
			throw new DomainValidationException("Password hash exceeds 255 characters");
		}
	}

	@Override
	public String toString() {
		return "[PROTECTED]";
	}
}
