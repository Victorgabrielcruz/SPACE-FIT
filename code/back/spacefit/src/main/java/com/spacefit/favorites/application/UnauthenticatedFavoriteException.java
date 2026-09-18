package com.spacefit.favorites.application;

/** A operação exige um Customer associado à sessão. */
public final class UnauthenticatedFavoriteException extends RuntimeException {
	public UnauthenticatedFavoriteException() {
		super("An authenticated customer is required");
	}
}
