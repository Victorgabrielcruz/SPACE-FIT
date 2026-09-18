package com.spacefit.favorites.infrastructure;

import com.spacefit.catalog.CatalogQueryApi;
import com.spacefit.favorites.application.FavoriteApplicationService;
import com.spacefit.favorites.application.port.FavoriteIdGenerator;
import com.spacefit.favorites.application.port.FavoriteRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.UUID;

/** Composição do módulo Favorites. */
@Configuration(proxyBeanMethods = false)
class FavoritesConfiguration {
	@Bean
	FavoriteIdGenerator favoriteIdGenerator() {
		return UUID::randomUUID;
	}

	@Bean
	FavoriteApplicationService favoriteApplicationService(FavoriteRepository favorites,
			CatalogQueryApi catalog, FavoriteIdGenerator ids, Clock clock) {
		return new FavoriteApplicationService(favorites, catalog, ids, clock);
	}
}
