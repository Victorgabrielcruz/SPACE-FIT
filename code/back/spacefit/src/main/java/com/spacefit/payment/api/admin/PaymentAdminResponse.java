package com.spacefit.payment.api.admin;

import com.spacefit.payment.application.PaymentAdminDetail;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.domain.payment.PaymentMethod;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PaymentAdminResponse(PaymentAdminSummaryResponse payment, List<AttemptResponse> attempts) {
	public PaymentAdminResponse {
		attempts = List.copyOf(attempts);
	}

	static PaymentAdminResponse from(PaymentAdminDetail detail) {
		return new PaymentAdminResponse(PaymentAdminSummaryResponse.from(detail.payment()),
				detail.attempts().stream().map(attempt -> new AttemptResponse(attempt.attemptId(),
						attempt.method(), attempt.status(), attempt.failureCode(), attempt.createdAt(),
						attempt.updatedAt())).toList());
	}

	public record AttemptResponse(UUID attemptId, PaymentMethod method, PaymentAttemptStatus status,
			String failureCode, Instant createdAt, Instant updatedAt) { }
}
