package com.spacefit.identity.application;

import java.util.UUID;

public final class UserNotFoundException extends IdentityApplicationException {

	public UserNotFoundException(UUID userId) {
		super("User not found: " + userId);
	}
}
