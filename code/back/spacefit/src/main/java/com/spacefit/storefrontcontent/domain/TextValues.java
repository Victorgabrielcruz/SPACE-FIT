package com.spacefit.storefrontcontent.domain;

import java.text.Normalizer;
import java.util.Locale;

/** Representa {@code TextValues} e concentra as regras de negócio relacionadas no módulo de conteúdo da vitrine. */
public final class TextValues {

	/** Inicializa {@code TextValues} e valida as invariantes necessárias. */
	private TextValues() {
	}

	/** Garante a pré-condição necessária para continuar a operação. */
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

	/** Executa a operação de domínio {@code optional} preservando as invariantes do agregado. */
	public static String optional(String value, int maxLength, String field) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return required(value, maxLength, field);
	}

	/** Valida as invariantes da operação e rejeita dados inconsistentes. */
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

	/** Indica se o ponto de código Unicode não é seguro para texto editorial. */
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
