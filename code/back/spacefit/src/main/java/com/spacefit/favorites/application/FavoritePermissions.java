package com.spacefit.favorites.application;

/** Permissão própria do módulo de favoritos. */
public final class FavoritePermissions {
	public static final String FAVORITE_MANAGE_OWN = "FAVORITE_MANAGE_OWN";
	public static final String HAS_FAVORITE_MANAGE_OWN = "hasAuthority('FAVORITE_MANAGE_OWN')";

	private FavoritePermissions() {
	}
}
