package com.spacefit.storefrontcontent.domain.home;

import com.spacefit.storefrontcontent.domain.DomainValidationException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Documenta os cenários automatizados de {@code HomePageConfigurationTest}. */
class HomePageConfigurationTest {

	private static final Instant NOW = Instant.parse("2026-09-08T10:00:00Z");
	private static final UUID ACTOR = UUID.randomUUID();

	/** Verifica o comportamento descrito pelo cenário {@code requiresExactlyOneOfEverySupportedSectionWithContiguousPositions}. */
	@Test
	void requiresExactlyOneOfEverySupportedSectionWithContiguousPositions() {
		UUID homeId = UUID.randomUUID();
		List<HomeSection> sections = sections(homeId);

		HomePageConfiguration home = HomePageConfiguration.create(homeId, sections, ACTOR, NOW);

		assertEquals(List.of(HomeSectionType.HERO, HomeSectionType.FEATURED_CATEGORIES,
				HomeSectionType.NEW_ARRIVALS, HomeSectionType.MUSA_FIT),
				home.sections().stream().map(HomeSection::type).toList());
		assertThrows(DomainValidationException.class,
				() -> HomePageConfiguration.create(homeId, sections.subList(0, 3), ACTOR, NOW));
		List<HomeSection> duplicateType = new ArrayList<>(sections);
		duplicateType.set(3, HomeSection.create(UUID.randomUUID(), homeId,
				HomeSectionType.HERO, null, true, 3));
		assertThrows(DomainValidationException.class,
				() -> HomePageConfiguration.create(homeId, duplicateType, ACTOR, NOW));
	}

	/** Verifica o comportamento descrito pelo cenário {@code updatesVisibilityAndNormalizesACompleteReorder}. */
	@Test
	void updatesVisibilityAndNormalizesACompleteReorder() {
		UUID homeId = UUID.randomUUID();
		HomePageConfiguration home = HomePageConfiguration.create(homeId, sections(homeId), ACTOR, NOW);
		List<UUID> reversed = home.sections().reversed().stream().map(HomeSection::id).toList();

		home.updateSection(home.sections().getFirst().id(), " Destaque principal ", false,
				ACTOR, NOW.plusSeconds(1));
		home.reorderSections(reversed, ACTOR, NOW.plusSeconds(2));

		assertEquals("Destaque principal", home.section(reversed.getLast()).title());
		assertFalse(home.section(reversed.getLast()).enabled());
		assertEquals(reversed, home.sections().stream().map(HomeSection::id).toList());
		assertEquals(NOW.plusSeconds(2), home.updatedAt());
	}

	/** Verifica o comportamento descrito pelo cenário {@code rejectsPartialUnknownOrDuplicateOrderAndSecondLogicalConfiguration}. */
	@Test
	void rejectsPartialUnknownOrDuplicateOrderAndSecondLogicalConfiguration() {
		UUID homeId = UUID.randomUUID();
		HomePageConfiguration home = HomePageConfiguration.create(homeId, sections(homeId), ACTOR, NOW);
		List<UUID> ids = home.sections().stream().map(HomeSection::id).toList();

		assertThrows(InvalidSectionOrderException.class,
				() -> home.reorderSections(ids.subList(0, 3), ACTOR, NOW.plusSeconds(1)));
		assertThrows(InvalidSectionOrderException.class,
				() -> home.reorderSections(List.of(ids.get(0), ids.get(0), ids.get(2), ids.get(3)),
						ACTOR, NOW.plusSeconds(1)));
		UUID candidateId = UUID.randomUUID();
		assertThrows(DomainValidationException.class,
				() -> HomePageConfiguration.create(candidateId, sections(candidateId),
						List.of(home), ACTOR, NOW));
	}

	/** Verifica o comportamento descrito pelo cenário {@code sections}. */
	private static List<HomeSection> sections(UUID homeId) {
		return List.of(
				HomeSection.create(UUID.randomUUID(), homeId, HomeSectionType.HERO, null, true, 0),
				HomeSection.create(UUID.randomUUID(), homeId, HomeSectionType.FEATURED_CATEGORIES, null, true, 1),
				HomeSection.create(UUID.randomUUID(), homeId, HomeSectionType.NEW_ARRIVALS, null, true, 2),
				HomeSection.create(UUID.randomUUID(), homeId, HomeSectionType.MUSA_FIT, null, true, 3));
	}
}
