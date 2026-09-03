package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.DomainValidationException;

public record PageRequest(int page, int size) {

	public PageRequest {
		if (page < 0 || size < 1 || size > 100) {
			throw new DomainValidationException("Page must be non-negative and size between 1 and 100");
		}
	}
}
