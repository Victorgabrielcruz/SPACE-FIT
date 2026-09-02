package com.spacefit.identity.application;

public final class InvalidCredentialsException extends IdentityApplicationException {

	public InvalidCredentialsException() {
		super("Invalid email or password");
	}
}
