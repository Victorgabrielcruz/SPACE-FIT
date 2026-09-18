package com.spacefit.favorites.api;

import com.spacefit.favorites.application.FavoritePage;

import java.util.List;

/** Página de favoritos pessoais. */
public record FavoriteListResponse(List<FavoriteResponse> content, int page, int size,
		long totalElements, int totalPages) {
	static FavoriteListResponse from(FavoritePage page) {
		return new FavoriteListResponse(page.content().stream().map(FavoriteResponse::from).toList(),
				page.page(), page.size(), page.totalElements(), page.totalPages());
	}
}
