package com.spacefit.favorites.application;

import com.spacefit.catalog.CatalogItemNotFoundException;
import com.spacefit.catalog.CatalogQueryApi;
import com.spacefit.favorites.application.port.FavoriteIdGenerator;
import com.spacefit.favorites.application.port.FavoriteRepository;
import com.spacefit.favorites.domain.Favorite;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Casos de uso idempotentes da lista pessoal de favoritos. */
public class FavoriteApplicationService {
	private static final int MAXIMUM_LOOKUP_SIZE = 50;

	private final FavoriteRepository favorites;
	private final CatalogQueryApi catalog;
	private final FavoriteIdGenerator ids;
	private final Clock clock;

	public FavoriteApplicationService(FavoriteRepository favorites, CatalogQueryApi catalog,
			FavoriteIdGenerator ids, Clock clock) {
		this.favorites = favorites;
		this.catalog = catalog;
		this.ids = ids;
		this.clock = clock;
	}

	@Transactional
	public Favorite add(UUID customerId, UUID productId) {
		requireIds(customerId, productId);
		return favorites.find(customerId, productId).orElseGet(() -> {
			try {
				if (!catalog.getProduct(productId).active()) throw new FavoriteProductNotFoundException();
			} catch (CatalogItemNotFoundException exception) {
				throw new FavoriteProductNotFoundException();
			}
			return favorites.save(new Favorite(ids.next(), customerId, productId, clock.instant()));
		});
	}

	@Transactional
	public void remove(UUID customerId, UUID productId) {
		requireIds(customerId, productId);
		favorites.delete(customerId, productId);
	}

	@Transactional(readOnly = true)
	public FavoritePage list(UUID customerId, int page, int size) {
		Objects.requireNonNull(customerId, "Customer id is required");
		if (page < 0 || size < 1 || size > 50) {
			throw new IllegalArgumentException("Favorite page must be >= 0 and size between 1 and 50");
		}
		long total = favorites.count(customerId);
		int pages = total == 0 ? 0 : (int) Math.ceil((double) total / size);
		return new FavoritePage(favorites.list(customerId, page, size), page, size, total, pages);
	}

	@Transactional(readOnly = true)
	public List<UUID> status(UUID customerId, Collection<UUID> productIds) {
		Objects.requireNonNull(customerId, "Customer id is required");
		var normalized = new LinkedHashSet<>(productIds == null ? List.<UUID>of() : productIds);
		normalized.remove(null);
		if (normalized.size() > MAXIMUM_LOOKUP_SIZE) {
			throw new IllegalArgumentException("At most 50 product ids can be checked at once");
		}
		return normalized.isEmpty() ? List.of() : favorites.findProductIds(customerId, normalized);
	}

	private static void requireIds(UUID customerId, UUID productId) {
		Objects.requireNonNull(customerId, "Customer id is required");
		Objects.requireNonNull(productId, "Product id is required");
	}
}
