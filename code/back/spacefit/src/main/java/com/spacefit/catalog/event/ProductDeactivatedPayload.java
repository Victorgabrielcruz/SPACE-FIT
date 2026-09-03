package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.UUID;

public record ProductDeactivatedPayload(UUID productId, long aggregateVersion, Instant deactivatedAt,
		UUID actorUserId, String reason) {
	public ProductDeactivatedPayload {
		productId = CatalogEventSupport.required(productId, "Product id is required");
		if (aggregateVersion < 0) throw new IllegalArgumentException("Aggregate version cannot be negative");
		deactivatedAt = CatalogEventSupport.required(deactivatedAt, "Product deactivation timestamp is required");
		actorUserId = CatalogEventSupport.required(actorUserId, "Actor user id is required");
		if (reason != null && reason.isBlank()) throw new IllegalArgumentException("Reason cannot be blank");
	}
}
