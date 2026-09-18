package com.spacefit.order.application;

/** Integrity failure: keep the publication incomplete for investigation and retry. */
public final class OrderPaymentAmountMismatchException extends RuntimeException {
	public OrderPaymentAmountMismatchException() { super("PAYMENT_AMOUNT_MISMATCH"); }
}
