package com.spacefit.storefrontcontent.domain;

public abstract class StorefrontContentDomainException extends RuntimeException {

	protected StorefrontContentDomainException(String message) {
		super(message);
	}

	protected StorefrontContentDomainException(String message, Throwable cause) {
		super(message, cause);
	}
}
