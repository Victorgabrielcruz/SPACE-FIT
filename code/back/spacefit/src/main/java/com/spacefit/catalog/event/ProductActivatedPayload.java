package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.UUID;

public record ProductActivatedPayload(UUID productId, long aggregateVersion, Instant activatedAt,
		UUID actorUserId) {
	public ProductActivatedPayload {
		productId = CatalogEventSupport.required(productId, "Product id is required");
		if (aggregateVersion < 0) throw new IllegalArgumentException("Aggregate version cannot be negative");
		activatedAt = CatalogEventSupport.required(activatedAt, "Product activation timestamp is required");
		actorUserId = CatalogEventSupport.required(actorUserId, "Actor user id is required");
	}
}
