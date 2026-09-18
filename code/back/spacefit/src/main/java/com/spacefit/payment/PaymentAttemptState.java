package com.spacefit.payment;

/** Status exposed across module boundaries without exposing the Payment aggregate. */
public enum PaymentAttemptState {
	QUEUED, PROCESSING, PENDING_PROVIDER, APPROVED, REJECTED, RETRYABLE_ERROR, CANCELLED
}
