package com.spacefit.identity.domain.user;

import com.spacefit.identity.domain.DomainValidationException;

import java.util.Locale;
import java.util.regex.Pattern;

public record NormalizedEmail(String value) {

	private static final int MAX_LENGTH = 254;
	private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

	public NormalizedEmail {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Email is required");
		}
		value = value.trim().toLowerCase(Locale.ROOT);
		if (value.length() > MAX_LENGTH || !EMAIL_PATTERN.matcher(value).matches()) {
			throw new DomainValidationException("Email is invalid");
		}
	}

	public static NormalizedEmail of(String rawEmail) {
		return new NormalizedEmail(rawEmail);
	}

	@Override
	public String toString() {
		return value;
	}
}
