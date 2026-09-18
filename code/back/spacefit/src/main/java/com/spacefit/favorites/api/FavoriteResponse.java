package com.spacefit.favorites.api;

import com.spacefit.favorites.domain.Favorite;

import java.time.Instant;
import java.util.UUID;

/** Contrato público sem customerId. */
public record FavoriteResponse(UUID id, UUID productId, Instant favoritedAt) {
	static FavoriteResponse from(Favorite favorite) {
		return new FavoriteResponse(favorite.id(), favorite.productId(), favorite.createdAt());
	}
}
