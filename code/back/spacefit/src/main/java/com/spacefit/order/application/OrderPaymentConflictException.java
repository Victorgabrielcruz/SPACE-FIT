package com.spacefit.order.application;

public final class OrderPaymentConflictException extends RuntimeException {
	public OrderPaymentConflictException() { super("Order payment state is inconsistent"); }
}
