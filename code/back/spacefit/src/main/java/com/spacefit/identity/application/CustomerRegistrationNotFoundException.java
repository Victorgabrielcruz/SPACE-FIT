package com.spacefit.identity.application;

public class CustomerRegistrationNotFoundException extends IdentityApplicationException {

	public CustomerRegistrationNotFoundException() {
		super("Customer registration was not found");
	}
}
