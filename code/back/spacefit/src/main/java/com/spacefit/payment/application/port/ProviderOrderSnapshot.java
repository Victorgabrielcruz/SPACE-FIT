package com.spacefit.payment.application.port;

import java.math.BigDecimal;
import java.util.UUID;

/** Allowlisted result of a server-to-server Orders API lookup. */
public record ProviderOrderSnapshot(String orderId, UUID attemptId, BigDecimal amount,
		String currency, Status status, String externalPaymentId, String paymentMethodType) {
	public enum Status { PENDING, APPROVED, REJECTED, EXPIRED, CANCELLED, UNSUPPORTED }
}
