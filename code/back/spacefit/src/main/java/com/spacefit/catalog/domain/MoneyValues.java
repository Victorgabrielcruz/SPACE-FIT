package com.spacefit.catalog.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class MoneyValues {

	private MoneyValues() {
	}

	public static BigDecimal nonNegative(BigDecimal value, String field) {
		if (value == null) {
			throw new DomainValidationException(field + " is required");
		}
		if (value.signum() < 0) {
			throw new DomainValidationException(field + " cannot be negative");
		}
		try {
			BigDecimal normalized = value.setScale(2, RoundingMode.UNNECESSARY);
			if (normalized.precision() > 19) {
				throw new DomainValidationException(field + " exceeds the supported precision");
			}
			return normalized;
		} catch (ArithmeticException exception) {
			throw new DomainValidationException(field + " cannot have more than two decimal places");
		}
	}
}
