package com.spacefit.messaging;

public final class RegistrationMessageTypes {

	public static final int VERSION = 1;
	public static final String CUSTOMER_REGISTRATION_REQUESTED = "identity.customer-registration-requested";
	public static final String CUSTOMER_REGISTERED = "customer.registered";
	public static final String CUSTOMER_REGISTRATION_FAILED = "customer.registration-failed";

	private RegistrationMessageTypes() {
	}
}
