package com.spacefit.identity.application;

import com.spacefit.identity.domain.authorization.RoleCode;

public final class RoleNotFoundException extends IdentityApplicationException {

	public RoleNotFoundException(RoleCode roleCode) {
		super("Role not found: " + roleCode);
	}
}
