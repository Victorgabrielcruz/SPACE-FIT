package com.spacefit.favorites.application;

/** Produto inexistente ou inativo não pode ser incluído em favoritos. */
public final class FavoriteProductNotFoundException extends RuntimeException {
	public FavoriteProductNotFoundException() {
		super("Product is not available for favorites");
	}
}
