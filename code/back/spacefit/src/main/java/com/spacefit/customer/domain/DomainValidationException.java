package com.spacefit.customer.domain;

public final class DomainValidationException extends CustomerDomainException {

	public DomainValidationException(String message) {
		super(message);
	}
}
