package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.util.Set;
import java.util.UUID;

public record AuthSessionView(UUID userId, UUID customerId, Set<RoleCode> roles,
		Set<PermissionCode> permissions, boolean authenticated) {

	public AuthSessionView {
		roles = Set.copyOf(roles);
		permissions = Set.copyOf(permissions);
	}
}
