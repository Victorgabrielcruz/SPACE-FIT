package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.TextValues;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public record StockReference(String type, UUID id) {

	public StockReference {
		type = normalizeType(type);
		Objects.requireNonNull(id, "Stock reference id is required");
	}

	public static String normalizeType(String value) {
		String normalized = TextValues.required(value, 40, "Stock reference type")
				.toUpperCase(Locale.ROOT);
		if (!normalized.matches("[A-Z][A-Z0-9_]*")) {
			throw new DomainValidationException("Stock reference type is invalid");
		}
		return normalized;
	}
}
