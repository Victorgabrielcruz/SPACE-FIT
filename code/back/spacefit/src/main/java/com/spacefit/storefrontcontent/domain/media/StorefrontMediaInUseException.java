package com.spacefit.storefrontcontent.domain.media;

import com.spacefit.storefrontcontent.domain.StorefrontContentDomainException;

public final class StorefrontMediaInUseException extends StorefrontContentDomainException {

	public StorefrontMediaInUseException() {
		super("Referenced storefront media cannot be removed");
	}
}
