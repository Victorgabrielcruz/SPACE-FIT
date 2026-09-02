package com.spacefit.identity.api.auth;

import com.spacefit.identity.application.model.AuthSessionView;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.util.Set;
import java.util.UUID;

public record AuthSessionResponse(UUID userId, UUID customerId, Set<RoleCode> roles,
		Set<PermissionCode> permissions, boolean authenticated) {

	public AuthSessionResponse {
		roles = Set.copyOf(roles);
		permissions = Set.copyOf(permissions);
	}

	public static AuthSessionResponse from(AuthSessionView view) {
		return new AuthSessionResponse(view.userId(), view.customerId(), view.roles(), view.permissions(),
				view.authenticated());
	}
}
