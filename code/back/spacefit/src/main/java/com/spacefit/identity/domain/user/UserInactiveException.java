package com.spacefit.identity.domain.user;

import com.spacefit.identity.domain.IdentityDomainException;

public final class UserInactiveException extends IdentityDomainException {

	public UserInactiveException() {
		super("User is inactive");
	}
}
