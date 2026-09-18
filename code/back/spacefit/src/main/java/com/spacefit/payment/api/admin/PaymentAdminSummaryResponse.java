package com.spacefit.payment.api.admin;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.PaymentView;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentAdminSummaryResponse(UUID paymentId, PaymentReferenceType referenceType,
		UUID referenceId, PaymentProviderType provider, PaymentStatus status, BigDecimal amount,
		String currency, String failureCode, Instant createdAt, Instant updatedAt, long version) {
	static PaymentAdminSummaryResponse from(PaymentView view) {
		return new PaymentAdminSummaryResponse(view.paymentId(), view.referenceType(), view.referenceId(),
				view.provider(), view.status(), view.amount(), view.currency(), view.failureCode(),
				view.createdAt(), view.updatedAt(), view.version());
	}
}
