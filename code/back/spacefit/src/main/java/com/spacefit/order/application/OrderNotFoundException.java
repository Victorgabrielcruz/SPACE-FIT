package com.spacefit.order.application;

public final class OrderNotFoundException extends RuntimeException {
	public OrderNotFoundException() { super("Order not found"); }
}
