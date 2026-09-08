package com.spacefit.storefrontcontent.domain;

public final class TextValues {

	private TextValues() {
	}

	public static String required(String value, int maxLength, String field) {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException(field + " is required");
		}
		String normalized = value.strip();
		if (normalized.length() > maxLength) {
			throw new DomainValidationException(field + " cannot exceed " + maxLength + " characters");
		}
		return normalized;
	}

	public static String optional(String value, int maxLength, String field) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return required(value, maxLength, field);
	}
}
