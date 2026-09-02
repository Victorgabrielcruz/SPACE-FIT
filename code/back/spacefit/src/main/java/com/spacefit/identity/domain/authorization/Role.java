package com.spacefit.identity.domain.authorization;

import com.spacefit.identity.domain.DomainValidationException;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class Role {

	private static final int MAX_DESCRIPTION_LENGTH = 255;

	private final UUID id;
	private final RoleCode code;
	private final String description;
	private final boolean active;
	private final Set<Permission> permissions;

	public Role(UUID id, RoleCode code, String description, boolean active, Set<Permission> permissions) {
		this.id = Objects.requireNonNull(id, "Role id is required");
		this.code = Objects.requireNonNull(code, "Role code is required");
		this.description = normalizeDescription(description);
		this.active = active;
		this.permissions = immutablePermissions(permissions);
		if (active && code.isReservedForFutureUse()) {
			throw new DomainValidationException("Reserved role cannot be activated in the MVP: " + code);
		}
	}

	private static String normalizeDescription(String description) {
		if (description == null || description.isBlank()) {
			throw new DomainValidationException("Role description is required");
		}
		String normalized = description.trim();
		if (normalized.length() > MAX_DESCRIPTION_LENGTH) {
			throw new DomainValidationException("Role description exceeds 255 characters");
		}
		return normalized;
	}

	private static Set<Permission> immutablePermissions(Set<Permission> permissions) {
		if (permissions == null) {
			throw new DomainValidationException("Role permissions are required");
		}
		if (permissions.stream().anyMatch(Objects::isNull)) {
			throw new DomainValidationException("Role permissions cannot contain null");
		}
		return Collections.unmodifiableSet(new LinkedHashSet<>(permissions));
	}

	public void requireActive() {
		if (!active) {
			throw new InactiveRoleException(code);
		}
	}

	public boolean grants(PermissionCode permissionCode) {
		return active && permissions.stream().anyMatch(permission -> permission.code() == permissionCode);
	}

	public UUID id() {
		return id;
	}

	public RoleCode code() {
		return code;
	}

	public String description() {
		return description;
	}

	public boolean active() {
		return active;
	}

	public Set<Permission> permissions() {
		return permissions;
	}

	@Override
	public boolean equals(Object other) {
		return this == other || other instanceof Role role && code == role.code;
	}

	@Override
	public int hashCode() {
		return code.hashCode();
	}
}
