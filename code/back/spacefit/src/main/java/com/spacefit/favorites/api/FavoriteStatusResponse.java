package com.spacefit.favorites.api;

import java.util.List;
import java.util.UUID;

/** Resultado do lookup em lote usado pelos cards da vitrine. */
public record FavoriteStatusResponse(List<UUID> favoriteProductIds) {
	public FavoriteStatusResponse {
		favoriteProductIds = List.copyOf(favoriteProductIds);
	}
}
