package com.spacefit.storefrontcontent.application.event;

import java.util.Objects;
import java.util.UUID;

/**
 * Internal application event. It has one consumer in the MVP: invalidate the
 * public storefront Home cache after the surrounding transaction commits.
 */
public record StorefrontHomeContentChanged(UUID correlationId) {

	public StorefrontHomeContentChanged {
		Objects.requireNonNull(correlationId, "Storefront content correlation id is required");
	}
}
