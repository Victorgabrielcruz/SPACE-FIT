package com.spacefit.identity.application;

public final class UnauthenticatedException extends IdentityApplicationException {

	public UnauthenticatedException() {
		super("Authentication is required");
	}
}
