package com.spacefit.cart.application;

public final class CartOwnershipException extends CartApplicationException {

	public CartOwnershipException() {
		super("Cart is not available for the authenticated customer");
	}
}
