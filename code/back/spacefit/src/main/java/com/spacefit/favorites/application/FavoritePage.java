package com.spacefit.favorites.application;

import com.spacefit.favorites.domain.Favorite;

import java.util.List;

/** Página ordenada de favoritos. */
public record FavoritePage(List<Favorite> content, int page, int size, long totalElements,
		int totalPages) {
	public FavoritePage {
		content = List.copyOf(content);
	}
}
