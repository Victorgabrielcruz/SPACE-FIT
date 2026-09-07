package com.spacefit.cart.application;

/** Cart permission names and reusable method-security expressions. */
public final class CartPermissions {

	public static final String CART_MANAGE_OWN = "CART_MANAGE_OWN";
	public static final String HAS_CART_MANAGE_OWN = "hasAuthority('CART_MANAGE_OWN')";

	private CartPermissions() {
	}
}
