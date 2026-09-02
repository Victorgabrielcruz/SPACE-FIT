package com.spacefit.customer.domain;

public abstract class CustomerDomainException extends RuntimeException {

	protected CustomerDomainException(String message) {
		super(message);
	}
}
