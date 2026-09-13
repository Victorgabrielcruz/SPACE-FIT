package com.spacefit.payment.domain.payment;

/** Allowlisted terminal rejection reasons; raw provider messages are never stored here. */
public enum PaymentFailureCode {
	DECLINED,
	EXPIRED,
	FRAUD_REJECTED
}
