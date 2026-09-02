package com.spacefit.identity.domain.audit;

import com.spacefit.identity.domain.IdentityDomainException;

public final class InvalidAuditMetadataException extends IdentityDomainException {

	public InvalidAuditMetadataException(String message) {
		super(message);
	}
}
