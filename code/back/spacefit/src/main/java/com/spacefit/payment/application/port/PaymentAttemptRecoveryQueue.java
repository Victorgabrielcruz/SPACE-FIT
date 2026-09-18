package com.spacefit.payment.application.port;

import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.domain.payment.PaymentMethod;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Leased, rate-limited scan independent of SQS delivery and DLQ retention. */
public interface PaymentAttemptRecoveryQueue {
	List<Claim> claim(int limit);
	void reschedule(Claim claim, int delaySeconds);

	record Claim(UUID attemptId, UUID paymentId, PaymentMethod method,
			PaymentAttemptStatus status, String externalOrderId, Instant createdAt,
			int recoveryAttempts) { }
}
