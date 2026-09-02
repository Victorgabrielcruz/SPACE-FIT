package com.spacefit.identity.application;

public final class EmailAlreadyRegisteredException extends IdentityApplicationException {

	public EmailAlreadyRegisteredException() {
		super("Email is already registered");
	}
}
