package com.spacefit.identity.api.admin;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.spacefit.identity.domain.authorization.RoleCode;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

public record ReplaceUserRolesRequest(@NotEmpty Set<@NotNull RoleCode> roles) {

	public ReplaceUserRolesRequest {
		roles = roles == null ? null : Set.copyOf(roles);
	}

	@JsonAnySetter
	public void rejectUnknownField(String field, Object value) {
		throw new IllegalArgumentException("Unknown role assignment field: " + field);
	}
}
