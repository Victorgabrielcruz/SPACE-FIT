package com.spacefit.payment;

import java.util.UUID;

/** Safe response for a queued or idempotently replayed Order payment attempt. */
public record PaymentAttemptAcceptedView(UUID paymentId, UUID attemptId, PaymentAttemptMethod method,
		PaymentAttemptState status, String statusUrl) { }
