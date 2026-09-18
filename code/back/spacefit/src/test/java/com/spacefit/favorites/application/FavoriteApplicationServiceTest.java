package com.spacefit.favorites.application;

import com.spacefit.catalog.CatalogProductSnapshot;
import com.spacefit.catalog.CatalogQueryApi;
import com.spacefit.favorites.application.port.FavoriteIdGenerator;
import com.spacefit.favorites.application.port.FavoriteRepository;
import com.spacefit.favorites.domain.Favorite;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FavoriteApplicationServiceTest {
	private static final Instant NOW = Instant.parse("2026-09-14T12:00:00Z");

	@Test
	void addIsIdempotentAndDoesNotRequeryCatalogForExistingFavorite() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		UUID productId = UUID.randomUUID();
		Favorite current = new Favorite(UUID.randomUUID(), customerId, productId, NOW);
		when(fixtures.favorites.find(customerId, productId)).thenReturn(Optional.of(current));

		assertSame(current, fixtures.service().add(customerId, productId));

		verify(fixtures.catalog, never()).getProduct(any());
		verify(fixtures.favorites, never()).save(any());
	}

	@Test
	void activeProductCanBeSavedAndInactiveProductIsRejected() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		UUID activeId = UUID.randomUUID();
		UUID inactiveId = UUID.randomUUID();
		when(fixtures.favorites.find(customerId, activeId)).thenReturn(Optional.empty());
		when(fixtures.favorites.find(customerId, inactiveId)).thenReturn(Optional.empty());
		when(fixtures.catalog.getProduct(activeId)).thenReturn(product(activeId, true));
		when(fixtures.catalog.getProduct(inactiveId)).thenReturn(product(inactiveId, false));
		when(fixtures.favorites.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

		Favorite saved = fixtures.service().add(customerId, activeId);

		assertEquals(activeId, saved.productId());
		assertEquals(NOW, saved.createdAt());
		assertThrows(FavoriteProductNotFoundException.class,
				() -> fixtures.service().add(customerId, inactiveId));
	}

	@Test
	void statusNormalizesDuplicatesAndEnforcesLookupLimit() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		UUID productId = UUID.randomUUID();
		when(fixtures.favorites.findProductIds(org.mockito.ArgumentMatchers.eq(customerId), any()))
				.thenReturn(List.of(productId));

		assertEquals(List.of(productId), fixtures.service().status(customerId,
				List.of(productId, productId)));
		assertThrows(IllegalArgumentException.class, () -> fixtures.service().status(customerId,
				java.util.stream.IntStream.range(0, 51).mapToObj(value -> UUID.randomUUID()).toList()));
	}

	private static CatalogProductSnapshot product(UUID id, boolean active) {
		return new CatalogProductSnapshot(id, UUID.randomUUID(), "Legging", "OUSE FLOW", active,
				List.of());
	}

	private static final class Fixtures {
		private final FavoriteRepository favorites = mock(FavoriteRepository.class);
		private final CatalogQueryApi catalog = mock(CatalogQueryApi.class);
		private final FavoriteIdGenerator ids = () -> UUID.fromString("00000000-0000-0000-0000-000000000001");

		private FavoriteApplicationService service() {
			return new FavoriteApplicationService(favorites, catalog, ids,
					Clock.fixed(NOW, ZoneOffset.UTC));
		}
	}
}
