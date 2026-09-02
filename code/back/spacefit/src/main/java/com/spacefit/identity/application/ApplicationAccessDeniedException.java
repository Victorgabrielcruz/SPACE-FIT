package com.spacefit.identity.application;

import com.spacefit.identity.domain.authorization.PermissionCode;

public final class ApplicationAccessDeniedException extends IdentityApplicationException {

	public ApplicationAccessDeniedException(PermissionCode permission) {
		super("Required permission is missing: " + permission);
	}
}
