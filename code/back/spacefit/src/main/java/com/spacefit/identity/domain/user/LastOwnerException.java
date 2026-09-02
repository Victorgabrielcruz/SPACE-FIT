package com.spacefit.identity.domain.user;

import com.spacefit.identity.domain.IdentityDomainException;

public final class LastOwnerException extends IdentityDomainException {

	public LastOwnerException() {
		super("The last active owner cannot be deactivated or lose the OWNER role");
	}
}
