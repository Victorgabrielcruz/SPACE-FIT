package com.spacefit.catalog.domain.label;

import com.spacefit.catalog.domain.DomainValidationException;

import java.util.Locale;

public record LabelCode(String value) {

	private static final long MAX_SEQUENCE = 99_999_999L;

	public LabelCode {
		if (value == null) {
			throw new DomainValidationException("Label code is required");
		}
		value = value.strip().toUpperCase(Locale.ROOT);
		if (!value.matches("SF-[0-9]{8}")) {
			throw new DomainValidationException("Label code must follow SF-00000000 format");
		}
	}

	public static LabelCode fromSequence(long sequence) {
		if (sequence <= 0 || sequence > MAX_SEQUENCE) {
			throw new DomainValidationException("Label sequence is outside the supported range");
		}
		return new LabelCode("SF-%08d".formatted(sequence));
	}
}
