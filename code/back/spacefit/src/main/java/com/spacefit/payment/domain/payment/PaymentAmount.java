package com.spacefit.payment.domain.payment;

import com.spacefit.payment.domain.PaymentValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Positive BRL amount, normalized to two decimal places without rounding. */
public record PaymentAmount(BigDecimal value) {

	public static final String CURRENCY = "BRL";

	public PaymentAmount {
		if (value == null || value.signum() <= 0) {
			throw new PaymentValidationException("Payment amount must be positive");
		}
		try {
			value = value.setScale(2, RoundingMode.UNNECESSARY);
		} catch (ArithmeticException exception) {
			throw new PaymentValidationException("Payment amount cannot have more than two decimal places");
		}
		if (value.precision() > 19) {
			throw new PaymentValidationException("Payment amount exceeds supported precision");
		}
	}

	public String currency() {
		return CURRENCY;
	}
}
