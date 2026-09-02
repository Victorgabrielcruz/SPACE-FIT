package com.spacefit.customer.domain.customer;

import com.spacefit.customer.domain.DomainValidationException;

import java.util.regex.Pattern;

public record PhoneNumber(String value) {

	private static final Pattern ACCEPTED_INPUT = Pattern.compile("^\\+?[0-9() .-]+$");
	private static final Pattern NON_DIGIT = Pattern.compile("\\D");

	public PhoneNumber {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Phone number is required");
		}
		String input = value.trim();
		if (!ACCEPTED_INPUT.matcher(input).matches()) {
			throw new DomainValidationException("Phone number is invalid");
		}
		boolean international = input.startsWith("+");
		String digits = NON_DIGIT.matcher(input).replaceAll("");
		if (digits.length() < 8 || digits.length() > 15) {
			throw new DomainValidationException("Phone number must contain between 8 and 15 digits");
		}
		value = international ? "+" + digits : digits;
	}

	public static PhoneNumber of(String value) {
		return new PhoneNumber(value);
	}

	@Override
	public String toString() {
		return value;
	}
}
