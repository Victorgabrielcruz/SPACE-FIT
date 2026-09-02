package com.spacefit.identity.application.model;

import java.util.UUID;

public record OwnerBootstrapResult(Status status, UUID ownerUserId) {

	public enum Status {
		DISABLED,
		ALREADY_EXISTS,
		CREATED
	}
}
