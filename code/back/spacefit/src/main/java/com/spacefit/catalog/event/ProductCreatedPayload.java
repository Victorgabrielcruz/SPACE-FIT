package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ProductCreatedPayload(UUID productId, UUID categoryId, String name, String brand,
		boolean active, long aggregateVersion, Instant createdAt) {
	public ProductCreatedPayload {
		productId = CatalogEventSupport.required(productId, "Product id is required");
		categoryId = CatalogEventSupport.required(categoryId, "Category id is required");
		name = Objects.requireNonNull(name, "Product name is required");
		if (aggregateVersion < 0) throw new IllegalArgumentException("Aggregate version cannot be negative");
		createdAt = CatalogEventSupport.required(createdAt, "Product creation timestamp is required");
	}
}
