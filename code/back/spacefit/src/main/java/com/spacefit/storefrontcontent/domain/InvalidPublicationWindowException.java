package com.spacefit.storefrontcontent.domain;

public final class InvalidPublicationWindowException extends DomainValidationException {

	public InvalidPublicationWindowException() {
		super("Publication start must precede publication end");
	}
}
