package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Internal event used to refresh catalog-dependent Storefront content. */
public record CategoriesChangedEvent(UUID correlationId, Instant changedAt) {
	public CategoriesChangedEvent {
		Objects.requireNonNull(correlationId, "Correlation id is required");
		Objects.requireNonNull(changedAt, "Category change timestamp is required");
	}
}
