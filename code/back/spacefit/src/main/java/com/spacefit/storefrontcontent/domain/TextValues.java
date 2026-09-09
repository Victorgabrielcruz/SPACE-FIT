package com.spacefit.storefrontcontent.domain;

import java.text.Normalizer;
import java.util.Locale;

public final class TextValues {

	private TextValues() {
	}

	public static String required(String value, int maxLength, String field) {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException(field + " is required");
		}
		String normalized = Normalizer.normalize(value, Normalizer.Form.NFC).strip();
		if (normalized.length() > maxLength) {
			throw new DomainValidationException(field + " cannot exceed " + maxLength + " characters");
		}
		validatePlainText(normalized, field);
		return normalized;
	}

	public static String optional(String value, int maxLength, String field) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return required(value, maxLength, field);
	}

	private static void validatePlainText(String value, String field) {
		String lowerCase = value.toLowerCase(Locale.ROOT);
		if (value.indexOf('<') >= 0 || value.indexOf('>') >= 0
				|| lowerCase.contains("javascript:") || lowerCase.contains("data:text/html")) {
			throw new DomainValidationException(field + " must be plain text");
		}
		for (int offset = 0; offset < value.length();) {
			int codePoint = value.codePointAt(offset);
			if (isUnsafeControl(codePoint)) {
				throw new DomainValidationException(field + " contains unsafe Unicode characters");
			}
			offset += Character.charCount(codePoint);
		}
	}

	private static boolean isUnsafeControl(int codePoint) {
		if (codePoint == '\n' || codePoint == '\r' || codePoint == '\t') return false;
		int type = Character.getType(codePoint);
		return Character.isISOControl(codePoint)
				|| type == Character.FORMAT
				|| type == Character.PRIVATE_USE
				|| type == Character.SURROGATE
				|| type == Character.UNASSIGNED;
	}
}
