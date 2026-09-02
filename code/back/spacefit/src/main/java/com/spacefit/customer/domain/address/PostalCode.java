package com.spacefit.customer.domain.address;

import com.spacefit.customer.domain.DomainValidationException;

import java.util.regex.Pattern;

public record PostalCode(String value) {

	private static final Pattern ACCEPTED_INPUT = Pattern.compile("^[0-9]{5}[ -]?[0-9]{3}$");

	public PostalCode {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Postal code is required");
		}
		String input = value.trim();
		if (!ACCEPTED_INPUT.matcher(input).matches()) {
			throw new DomainValidationException("Postal code must contain exactly 8 digits");
		}
		value = input.replace("-", "").replace(" ", "");
	}

	public static PostalCode of(String value) {
		return new PostalCode(value);
	}

	public String formatted() {
		return value.substring(0, 5) + "-" + value.substring(5);
	}

	@Override
	public String toString() {
		return value;
	}
}
