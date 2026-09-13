package com.spacefit.storefrontcontent.domain.hero;

import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.ContentPublicationStateException;
import com.spacefit.storefrontcontent.domain.DomainValidationException;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.InvalidPublicationWindowException;
import com.spacefit.storefrontcontent.domain.PublicationStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Documenta os cenários automatizados de {@code HeroBannerTest}. */
class HeroBannerTest {

	private static final Instant NOW = Instant.parse("2026-09-08T10:00:00Z");
	private static final UUID ACTOR = UUID.randomUUID();

	/** Verifica o comportamento descrito pelo cenário {@code publishesOnlyInsideInclusiveExclusiveWindowAndArchivesIdempotently}. */
	@Test
	void publishesOnlyInsideInclusiveExclusiveWindowAndArchivesIdempotently() {
		HeroBanner hero = hero(UUID.randomUUID(), 1, NOW);
		Instant from = NOW.plusSeconds(10);
		Instant until = NOW.plusSeconds(20);

		hero.publish(from, until, ACTOR, NOW.plusSeconds(1));

		assertFalse(hero.effectivelyPublishedAt(from.minusNanos(1)));
		assertTrue(hero.effectivelyPublishedAt(from));
		assertTrue(hero.effectivelyPublishedAt(until.minusNanos(1)));
		assertFalse(hero.effectivelyPublishedAt(until));
		assertTrue(hero.archive(ACTOR, NOW.plusSeconds(2)));
		assertFalse(hero.archive(ACTOR, NOW.plusSeconds(3)));
		assertEquals(PublicationStatus.ARCHIVED, hero.status());
	}

	/** Verifica o comportamento descrito pelo cenário {@code forbidsInvalidTransitionsReactivationAndDeletingPublishedContent}. */
	@Test
	void forbidsInvalidTransitionsReactivationAndDeletingPublishedContent() {
		HeroBanner draft = hero(UUID.randomUUID(), 1, NOW);
		assertThrows(ContentPublicationStateException.class,
				() -> draft.archive(ACTOR, NOW.plusSeconds(1)));
		assertThrows(InvalidPublicationWindowException.class,
				() -> draft.publish(NOW.plusSeconds(10), NOW.plusSeconds(5), ACTOR, NOW.plusSeconds(1)));

		HeroBanner published = hero(UUID.randomUUID(), 1, NOW);
		published.publish(null, null, ACTOR, NOW.plusSeconds(1));
		assertThrows(ContentPublicationStateException.class, published::requireDeletable);
		assertThrows(ContentPublicationStateException.class,
				() -> published.publish(null, null, ACTOR, NOW.plusSeconds(2)));
		published.archive(ACTOR, NOW.plusSeconds(2));
		assertThrows(ContentPublicationStateException.class,
				() -> published.update("x", null, "x", null, UUID.randomUUID(), null,
						"alt", false, FocalPoint.centered(), ContentLink.none(), 0,
						ACTOR, NOW.plusSeconds(3)));
	}

	/** Verifica o comportamento descrito pelo cenário {@code validatesAccessibleImageAndUsesDesktopAsMobileFallback}. */
	@Test
	void validatesAccessibleImageAndUsesDesktopAsMobileFallback() {
		UUID desktop = UUID.randomUUID();
		HeroBanner hero = HeroBanner.create(UUID.randomUUID(), "Hero", null, "Title", null,
				desktop, null, "Description", false, FocalPoint.centered(), ContentLink.none(),
				0, ACTOR, NOW);

		assertEquals(desktop, hero.effectiveMobileMediaId());
		assertThrows(DomainValidationException.class,
				() -> HeroBanner.create(UUID.randomUUID(), "Hero", null, "Title", null,
						desktop, null, null, false, FocalPoint.centered(), ContentLink.none(),
						0, ACTOR, NOW));
		assertThrows(DomainValidationException.class,
				() -> HeroBanner.create(UUID.randomUUID(), "Hero", null, "Title", null,
						desktop, null, "Alt", true, FocalPoint.centered(), ContentLink.none(),
						0, ACTOR, NOW));
	}

	/** Verifica o comportamento descrito pelo cenário {@code selectsWinnerByPriorityThenWindowThenUpdateAndId}. */
	@Test
	void selectsWinnerByPriorityThenWindowThenUpdateAndId() {
		UUID firstId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID secondId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		HeroBanner lowPriority = hero(UUID.randomUUID(), 1, NOW);
		HeroBanner olderWindow = hero(UUID.randomUUID(), 2, NOW);
		HeroBanner firstIdWinner = hero(firstId, 2, NOW.plusSeconds(1));
		HeroBanner secondIdLoser = hero(secondId, 2, NOW.plusSeconds(1));
		lowPriority.publish(null, null, ACTOR, NOW.plusSeconds(2));
		olderWindow.publish(NOW.minusSeconds(20), null, ACTOR, NOW.plusSeconds(2));
		firstIdWinner.publish(NOW.minusSeconds(10), null, ACTOR, NOW.plusSeconds(2));
		secondIdLoser.publish(NOW.minusSeconds(10), null, ACTOR, NOW.plusSeconds(2));

		HeroBanner selected = HeroBannerSelector.select(
				List.of(lowPriority, olderWindow, secondIdLoser, firstIdWinner), NOW.plusSeconds(3)).orElseThrow();

		assertEquals(firstId, selected.id());
	}

	/** Verifica o comportamento descrito pelo cenário {@code hero}. */
	private static HeroBanner hero(UUID id, int priority, Instant createdAt) {
		return HeroBanner.create(id, "Principal", "Coleção", "Movimente-se", "Descrição",
				UUID.randomUUID(), null, "Modelo usando roupa esportiva", false,
				FocalPoint.centered(), ContentLink.none(), priority, ACTOR, createdAt);
	}
}
