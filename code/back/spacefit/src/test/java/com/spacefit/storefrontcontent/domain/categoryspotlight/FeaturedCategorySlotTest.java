package com.spacefit.storefrontcontent.domain.categoryspotlight;

import com.spacefit.storefrontcontent.domain.DomainValidationException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Documenta os cenários automatizados de {@code FeaturedCategorySlotTest}. */
class FeaturedCategorySlotTest {

	private static final Instant NOW = Instant.parse("2026-09-08T10:00:00Z");

	/** Verifica o comportamento descrito pelo cenário {@code validatesExternalCategoryUniquenessAndContiguousPositions}. */
	@Test
	void validatesExternalCategoryUniquenessAndContiguousPositions() {
		UUID homeId = UUID.randomUUID();
		UUID categoryId = UUID.randomUUID();
		FeaturedCategorySlot first = FeaturedCategorySlot.create(
				UUID.randomUUID(), homeId, categoryId, 0, NOW);
		FeaturedCategorySlot duplicate = FeaturedCategorySlot.create(
				UUID.randomUUID(), homeId, categoryId, 1, NOW);

		assertThrows(DuplicateFeaturedCategoryException.class,
				() -> FeaturedCategorySlot.validateSelection(homeId, List.of(first, duplicate)));
		FeaturedCategorySlot gap = FeaturedCategorySlot.create(
				UUID.randomUUID(), homeId, UUID.randomUUID(), 2, NOW);
		assertThrows(DomainValidationException.class,
				() -> FeaturedCategorySlot.validateSelection(homeId, List.of(first, gap)));
	}

	/** Verifica o comportamento descrito pelo cenário {@code reordersOnlyWithTheCompleteSet}. */
	@Test
	void reordersOnlyWithTheCompleteSet() {
		UUID homeId = UUID.randomUUID();
		FeaturedCategorySlot first = FeaturedCategorySlot.create(
				UUID.randomUUID(), homeId, UUID.randomUUID(), 0, NOW);
		FeaturedCategorySlot second = FeaturedCategorySlot.create(
				UUID.randomUUID(), homeId, UUID.randomUUID(), 1, NOW);

		FeaturedCategorySlot.reorderAll(List.of(first, second), List.of(second.id(), first.id()),
				NOW.plusSeconds(1));

		assertEquals(1, first.position());
		assertEquals(0, second.position());
		assertThrows(DomainValidationException.class,
				() -> FeaturedCategorySlot.reorderAll(List.of(first, second), List.of(first.id()),
						NOW.plusSeconds(2)));
	}
}
