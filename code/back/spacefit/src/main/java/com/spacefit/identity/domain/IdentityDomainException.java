package com.spacefit.identity.domain;

public abstract class IdentityDomainException extends RuntimeException {

	protected IdentityDomainException(String message) {
		super(message);
	}
}
