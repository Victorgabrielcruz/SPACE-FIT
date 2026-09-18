package com.spacefit.payment.application;

import com.spacefit.payment.PaymentView;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.domain.payment.PaymentMethod;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PaymentAdminDetail(PaymentView payment, List<Attempt> attempts) {
	public PaymentAdminDetail {
		attempts = List.copyOf(attempts);
	}

	public record Attempt(UUID attemptId, PaymentMethod method, PaymentAttemptStatus status,
			String failureCode, Instant createdAt, Instant updatedAt) { }
}
