package com.spacefit.customer.application;

/** Customer permission names and reusable method-security expressions. */
public final class CustomerPermissions {

	public static final String CUSTOMER_READ_OWN = "CUSTOMER_READ_OWN";
	public static final String CUSTOMER_UPDATE_OWN = "CUSTOMER_UPDATE_OWN";
	public static final String ADDRESS_MANAGE_OWN = "ADDRESS_MANAGE_OWN";
	public static final String CUSTOMER_READ_ALL = "CUSTOMER_READ_ALL";

	public static final String HAS_CUSTOMER_READ_OWN = "hasAuthority('CUSTOMER_READ_OWN')";
	public static final String HAS_CUSTOMER_UPDATE_OWN = "hasAuthority('CUSTOMER_UPDATE_OWN')";
	public static final String HAS_ADDRESS_MANAGE_OWN = "hasAuthority('ADDRESS_MANAGE_OWN')";
	public static final String HAS_CUSTOMER_READ_ALL = "hasAuthority('CUSTOMER_READ_ALL')";

	private CustomerPermissions() {
	}
}
