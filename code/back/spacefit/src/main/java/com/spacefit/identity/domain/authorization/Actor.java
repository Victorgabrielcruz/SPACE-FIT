package com.spacefit.identity.domain.authorization;

import com.spacefit.identity.domain.DomainValidationException;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record Actor(UUID userId, ActorType type, Set<PermissionCode> permissions) {

	public Actor {
		type = Objects.requireNonNull(type, "Actor type is required");
		if (type == ActorType.USER && userId == null) {
			throw new DomainValidationException("A user actor requires a user id");
		}
		if (permissions == null || permissions.stream().anyMatch(Objects::isNull)) {
			throw new DomainValidationException("Actor permissions are required and cannot contain null");
		}
		permissions = Collections.unmodifiableSet(new LinkedHashSet<>(permissions));
	}

	public boolean hasPermission(PermissionCode permissionCode) {
		return permissions.contains(permissionCode);
	}
}
