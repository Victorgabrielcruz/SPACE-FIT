package com.spacefit.identity.domain.authorization;

import com.spacefit.identity.domain.IdentityDomainException;

public final class InactiveRoleException extends IdentityDomainException {

	public InactiveRoleException(RoleCode roleCode) {
		super("Role is inactive: " + roleCode);
	}
}
