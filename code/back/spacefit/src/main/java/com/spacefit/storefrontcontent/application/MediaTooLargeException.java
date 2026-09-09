package com.spacefit.storefrontcontent.application;

import com.spacefit.storefrontcontent.domain.StorefrontContentDomainException;

public final class MediaTooLargeException extends StorefrontContentDomainException {
	public MediaTooLargeException() { super("Media file exceeds the maximum allowed size"); }
}
