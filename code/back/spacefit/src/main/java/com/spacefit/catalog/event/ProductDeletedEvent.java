package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Internal event used to remove links to a product that no longer exists. */
public record ProductDeletedEvent(UUID productId, UUID actorId, UUID correlationId, Instant deletedAt) {
	public ProductDeletedEvent {
		Objects.requireNonNull(productId, "Product id is required");
		Objects.requireNonNull(actorId, "Actor id is required");
		Objects.requireNonNull(correlationId, "Correlation id is required");
		Objects.requireNonNull(deletedAt, "Deletion timestamp is required");
	}
}
