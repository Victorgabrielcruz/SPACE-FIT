package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.authorization.RoleCode;

public record UserSearchCriteria(String email, Boolean active, RoleCode role) {

	public UserSearchCriteria {
		email = email == null || email.isBlank() ? null : email.trim().toLowerCase();
	}
}
