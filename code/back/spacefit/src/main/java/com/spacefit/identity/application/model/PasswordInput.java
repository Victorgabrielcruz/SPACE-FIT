package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.DomainValidationException;

import java.util.Arrays;

public final class PasswordInput implements AutoCloseable {

	private static final int MIN_LENGTH = 12;
	private static final int MAX_LENGTH = 64;

	private final char[] value;

	public PasswordInput(char[] value) {
		if (value == null) {
			throw new DomainValidationException("Password is required");
		}
		int codePoints = Character.codePointCount(value, 0, value.length);
		if (codePoints < MIN_LENGTH || codePoints > MAX_LENGTH) {
			throw new DomainValidationException("Password must contain between 12 and 64 characters");
		}
		this.value = value.clone();
	}

	public char[] copy() {
		return value.clone();
	}

	@Override
	public void close() {
		Arrays.fill(value, '\0');
	}

	@Override
	public String toString() {
		return "[PROTECTED]";
	}
}
