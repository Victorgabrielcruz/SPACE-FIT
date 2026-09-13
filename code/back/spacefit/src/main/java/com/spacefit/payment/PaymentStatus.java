package com.spacefit.payment;

/** Payment lifecycle; REFUNDED is reserved for a later use case. */
public enum PaymentStatus {
	PENDING,
	APPROVED,
	REJECTED,
	CANCELLED,
	REFUNDED
}
