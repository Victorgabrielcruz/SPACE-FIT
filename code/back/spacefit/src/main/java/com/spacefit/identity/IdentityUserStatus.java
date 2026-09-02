package com.spacefit.identity;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record IdentityUserStatus(UUID userId, boolean active, Set<String> roles, Set<String> permissions) {

	public IdentityUserStatus {
		userId = Objects.requireNonNull(userId, "User id is required");
		roles = Set.copyOf(Objects.requireNonNull(roles, "Roles are required"));
		permissions = Set.copyOf(Objects.requireNonNull(permissions, "Permissions are required"));
	}
}
