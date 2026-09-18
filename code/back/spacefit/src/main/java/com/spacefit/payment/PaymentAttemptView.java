package com.spacefit.payment;

import java.time.Instant;
import java.util.UUID;

/** Display-only latest attempt; no provider IDs, credentials or raw responses. */
public record PaymentAttemptView(UUID attemptId, PaymentAttemptMethod method, PaymentAttemptState status,
		String failureCode, Instant expiresAt, Instant lastUpdatedAt) { }
