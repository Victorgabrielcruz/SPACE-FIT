package com.spacefit.identity.domain.authorization;

import com.spacefit.identity.domain.DomainValidationException;

import java.util.Objects;
import java.util.UUID;

public final class Permission {

	private static final int MAX_DESCRIPTION_LENGTH = 255;

	private final UUID id;
	private final PermissionCode code;
	private final String description;

	public Permission(UUID id, PermissionCode code, String description) {
		this.id = Objects.requireNonNull(id, "Permission id is required");
		this.code = Objects.requireNonNull(code, "Permission code is required");
		this.description = normalizeDescription(description);
	}

	private static String normalizeDescription(String description) {
		if (description == null || description.isBlank()) {
			throw new DomainValidationException("Permission description is required");
		}
		String normalized = description.trim();
		if (normalized.length() > MAX_DESCRIPTION_LENGTH) {
			throw new DomainValidationException("Permission description exceeds 255 characters");
		}
		return normalized;
	}

	public UUID id() {
		return id;
	}

	public PermissionCode code() {
		return code;
	}

	public String description() {
		return description;
	}

	@Override
	public boolean equals(Object other) {
		return this == other || other instanceof Permission permission && code == permission.code;
	}

	@Override
	public int hashCode() {
		return code.hashCode();
	}
}
