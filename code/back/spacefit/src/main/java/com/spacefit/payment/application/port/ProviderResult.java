package com.spacefit.payment.application.port;

import com.spacefit.payment.domain.PaymentValidationException;
import com.spacefit.payment.domain.payment.PaymentFailureCode;

import java.time.Instant;

/** Safe, allowlisted outcome; never carries a raw provider response or card data. */
public record ProviderResult(ProviderResultStatus status, String externalOrderId,
		String externalPaymentId, PaymentFailureCode failureCode, Instant providerExpiresAt) {
	public ProviderResult {
		if (status == null) throw new PaymentValidationException("Provider result status is required");
		if (status == ProviderResultStatus.REJECTED && failureCode == null
				|| status != ProviderResultStatus.REJECTED && failureCode != null) {
			throw new PaymentValidationException("Provider result failure code is inconsistent");
		}
		if (status != ProviderResultStatus.PENDING && providerExpiresAt != null) {
			throw new PaymentValidationException("Provider result expiry requires pending status");
		}
		validateId(externalOrderId);
		validateId(externalPaymentId);
	}

	public static ProviderResult approved(String externalPaymentId) {
		return new ProviderResult(ProviderResultStatus.APPROVED, null, externalPaymentId, null, null);
	}

	public static ProviderResult rejected(String externalPaymentId, PaymentFailureCode code) {
		return new ProviderResult(ProviderResultStatus.REJECTED, null, externalPaymentId, code, null);
	}

	private static void validateId(String value) {
		if (value != null && (value.isBlank() || !value.equals(value.trim()) || value.length() > 128)) {
			throw new PaymentValidationException("Provider result external id is invalid");
		}
	}
}
