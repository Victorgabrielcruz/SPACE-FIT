package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.DomainValidationException;

public record PageRequest(int page, int size) {

	private static final int MAX_SIZE = 100;

	public PageRequest {
		if (page < 0) {
			throw new DomainValidationException("Page cannot be negative");
		}
		if (size < 1 || size > MAX_SIZE) {
			throw new DomainValidationException("Page size must be between 1 and 100");
		}
	}
}
