package com.spacefit.storefrontcontent.application;

import com.spacefit.storefrontcontent.domain.StorefrontContentDomainException;

import java.util.UUID;

public final class InactiveCatalogReferenceException extends StorefrontContentDomainException {

	public InactiveCatalogReferenceException(String type, UUID id) {
		super("Active Catalog " + type + " was not found: " + id);
	}
}
