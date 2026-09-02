package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.util.Set;
import java.util.stream.Collectors;

public record RoleView(RoleCode code, String description, boolean active, Set<PermissionCode> permissions) {

	public static RoleView from(Role role) {
		return new RoleView(role.code(), role.description(), role.active(), role.permissions().stream()
				.map(permission -> permission.code()).collect(Collectors.toUnmodifiableSet()));
	}
}
