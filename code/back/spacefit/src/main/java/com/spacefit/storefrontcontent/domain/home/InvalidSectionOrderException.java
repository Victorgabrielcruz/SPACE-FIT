package com.spacefit.storefrontcontent.domain.home;

import com.spacefit.storefrontcontent.domain.DomainValidationException;

public final class InvalidSectionOrderException extends DomainValidationException {

	public InvalidSectionOrderException(String message) {
		super(message);
	}
}
