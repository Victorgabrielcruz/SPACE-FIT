package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.User;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record UserAdminView(UUID id, String email, boolean active, Set<RoleCode> roles,
		Set<PermissionCode> permissions, Instant lastLoginAt, Instant createdAt, Instant updatedAt, long version) {

	public static UserAdminView from(User user) {
		Set<RoleCode> roles = user.roles().stream().map(role -> role.code()).collect(Collectors.toUnmodifiableSet());
		Set<PermissionCode> permissions = user.roles().stream()
				.flatMap(role -> role.permissions().stream())
				.filter(permission -> user.hasPermission(permission.code()))
				.map(permission -> permission.code())
				.collect(Collectors.toUnmodifiableSet());
		return new UserAdminView(user.id(), user.email().value(), user.active(), roles, permissions,
				user.lastLoginAt(), user.createdAt(), user.updatedAt(), user.version());
	}
}
