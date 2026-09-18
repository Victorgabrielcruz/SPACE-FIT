package com.spacefit.favorites.application.port;

import java.util.UUID;

/** Gera identificadores opacos para favoritos. */
@FunctionalInterface
public interface FavoriteIdGenerator {
	UUID next();
}
