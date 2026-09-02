package com.spacefit.identity.api.admin;

import com.spacefit.identity.application.model.RoleView;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.util.Set;
import java.util.stream.Collectors;

public record RoleResponse(RoleCode code, String description, boolean active, Set<PermissionResponse> permissions) {

	public RoleResponse {
		permissions = Set.copyOf(permissions);
	}

	public static RoleResponse from(RoleView view) {
		return new RoleResponse(view.code(), view.description(), view.active(), view.permissions().stream()
				.map(PermissionResponse::new).collect(Collectors.toUnmodifiableSet()));
	}
}
