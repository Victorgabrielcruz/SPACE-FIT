package com.spacefit.storefrontcontent.application;

import com.spacefit.storefrontcontent.domain.StorefrontContentDomainException;

public final class ContentVersionConflictException extends StorefrontContentDomainException {

	public ContentVersionConflictException(long expected, long actual) {
		super("Content version conflict: expected " + expected + " but found " + actual);
	}

	public ContentVersionConflictException() {
		super("Content was changed by another transaction");
	}
}
