package com.spacefit.customer.domain.address;

import com.spacefit.customer.domain.DomainValidationException;

import java.util.Locale;

public enum BrazilianState {
	AC, AL, AP, AM, BA, CE, DF, ES, GO, MA, MT, MS, MG, PA, PB, PR, PE, PI, RJ, RN, RS, RO, RR, SC, SP, SE, TO;

	public static BrazilianState from(String value) {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Brazilian state is required");
		}
		try {
			return valueOf(value.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			throw new DomainValidationException("Brazilian state is invalid");
		}
	}
}
