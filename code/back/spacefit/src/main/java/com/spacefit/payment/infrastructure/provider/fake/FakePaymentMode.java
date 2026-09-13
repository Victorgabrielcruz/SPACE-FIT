package com.spacefit.payment.infrastructure.provider.fake;

/** Server-side/test-only outcome policy; never read from a customer request. */
public enum FakePaymentMode {
	ALWAYS_APPROVE,
	ALWAYS_REJECT,
	ALWAYS_RETRYABLE_ERROR,
	FAIL_ONCE_THEN_APPROVE
}
