package com.spacefit.storefrontcontent.application;

import com.spacefit.storefrontcontent.domain.StorefrontContentDomainException;

import java.util.UUID;

public class StorefrontContentNotFoundException extends StorefrontContentDomainException {

	public StorefrontContentNotFoundException(String resource, UUID id) {
		super(resource + " was not found: " + id);
	}

	public StorefrontContentNotFoundException(String resource) {
		super(resource + " was not found");
	}
}
