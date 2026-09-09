package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Internal event used to remove Storefront references to a deleted category. */
public record CategoryDeletedEvent(UUID categoryId, UUID actorId, UUID correlationId, Instant deletedAt) {
	public CategoryDeletedEvent {
		Objects.requireNonNull(categoryId, "Category id is required");
		Objects.requireNonNull(actorId, "Actor id is required");
		Objects.requireNonNull(correlationId, "Correlation id is required");
		Objects.requireNonNull(deletedAt, "Deletion timestamp is required");
	}
}
