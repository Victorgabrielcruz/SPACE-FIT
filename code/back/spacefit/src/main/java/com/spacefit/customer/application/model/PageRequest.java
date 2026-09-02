package com.spacefit.customer.application.model;

import com.spacefit.customer.domain.DomainValidationException;

public record PageRequest(int page, int size) {

	public PageRequest {
		if (page < 0) {
			throw new DomainValidationException("Page cannot be negative");
		}
		if (size < 1 || size > 100) {
			throw new DomainValidationException("Page size must be between 1 and 100");
		}
	}
}
