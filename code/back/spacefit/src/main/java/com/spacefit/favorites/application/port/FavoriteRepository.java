package com.spacefit.favorites.application.port;

import com.spacefit.favorites.domain.Favorite;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de persistência sempre restrita ao proprietário. */
public interface FavoriteRepository {
	Optional<Favorite> find(UUID customerId, UUID productId);
	Favorite save(Favorite favorite);
	void delete(UUID customerId, UUID productId);
	List<Favorite> list(UUID customerId, int page, int size);
	long count(UUID customerId);
	List<UUID> findProductIds(UUID customerId, Collection<UUID> productIds);
}
