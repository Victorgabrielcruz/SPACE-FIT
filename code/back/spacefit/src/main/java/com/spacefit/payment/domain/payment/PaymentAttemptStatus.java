package com.spacefit.payment.domain.payment;

public enum PaymentAttemptStatus {
	QUEUED,
	PROCESSING,
	PENDING_PROVIDER,
	APPROVED,
	REJECTED,
	RETRYABLE_ERROR,
	CANCELLED;

	public boolean isActive() {
		return this == QUEUED || this == PROCESSING || this == PENDING_PROVIDER
				|| this == RETRYABLE_ERROR;
	}
}
