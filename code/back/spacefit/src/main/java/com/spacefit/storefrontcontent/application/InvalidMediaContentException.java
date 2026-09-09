package com.spacefit.storefrontcontent.application;

import com.spacefit.storefrontcontent.domain.StorefrontContentDomainException;

public final class InvalidMediaContentException extends StorefrontContentDomainException {
	public InvalidMediaContentException(String message) { super(message); }
}
