package com.spacefit.storefrontcontent.domain.categoryspotlight;

import com.spacefit.storefrontcontent.domain.StorefrontContentDomainException;

public final class DuplicateFeaturedCategoryException extends StorefrontContentDomainException {

	public DuplicateFeaturedCategoryException() {
		super("A category can be featured only once on the home page");
	}
}
