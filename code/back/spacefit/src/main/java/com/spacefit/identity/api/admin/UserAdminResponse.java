package com.spacefit.identity.api.admin;

import com.spacefit.identity.application.model.UserAdminView;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record UserAdminResponse(UUID id, String email, boolean active, Set<RoleCode> roles,
		Set<PermissionCode> permissions, Instant lastLoginAt, Instant createdAt, Instant updatedAt, long version) {

	public UserAdminResponse {
		roles = Set.copyOf(roles);
		permissions = Set.copyOf(permissions);
	}

	public static UserAdminResponse from(UserAdminView view) {
		return new UserAdminResponse(view.id(), view.email(), view.active(), view.roles(), view.permissions(),
				view.lastLoginAt(), view.createdAt(), view.updatedAt(), view.version());
	}
}
