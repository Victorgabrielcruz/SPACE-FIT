package com.spacefit.identity.domain.user;

import com.spacefit.identity.domain.IdentityDomainException;

import java.time.Instant;

public final class UserLockedException extends IdentityDomainException {

	public UserLockedException(Instant lockedUntil) {
		super("User is locked until " + lockedUntil);
	}
}
