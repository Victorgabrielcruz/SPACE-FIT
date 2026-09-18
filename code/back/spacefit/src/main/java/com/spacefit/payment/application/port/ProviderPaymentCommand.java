package com.spacefit.payment.application.port;

import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.domain.PaymentValidationException;
import com.spacefit.payment.domain.payment.PaymentAmount;
import com.spacefit.payment.domain.payment.PaymentMethod;

import java.math.BigDecimal;
import java.util.UUID;

/** Non-sensitive provider input. idempotencyKey is attemptId, or paymentId for synchronous CounterSale. */
public record ProviderPaymentCommand(UUID idempotencyKey, UUID paymentId,
		PaymentReferenceType referenceType, UUID referenceId, BigDecimal amount,
		String currency, UUID correlationId, PaymentMethod method) {
	public ProviderPaymentCommand {
		if (idempotencyKey == null || paymentId == null || referenceType == null
				|| referenceId == null || correlationId == null || method == null) {
			throw new PaymentValidationException("Provider payment identifiers and method are required");
		}
		amount = new PaymentAmount(amount).value();
		if (!PaymentAmount.CURRENCY.equals(currency)) {
			throw new PaymentValidationException("Provider payment currency must be BRL");
		}
	}
}
