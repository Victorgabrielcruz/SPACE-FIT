package com.spacefit.favorites.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Relação imutável entre um cliente e um produto salvo. */
public record Favorite(UUID id, UUID customerId, UUID productId, Instant createdAt) {
	public Favorite {
		Objects.requireNonNull(id, "Favorite id is required");
		Objects.requireNonNull(customerId, "Favorite customer id is required");
		Objects.requireNonNull(productId, "Favorite product id is required");
		Objects.requireNonNull(createdAt, "Favorite creation time is required");
	}
}
