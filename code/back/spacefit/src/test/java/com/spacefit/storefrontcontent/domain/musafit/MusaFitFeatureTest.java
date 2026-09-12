package com.spacefit.storefrontcontent.domain.musafit;

import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.ContentPublicationStateException;
import com.spacefit.storefrontcontent.domain.DomainValidationException;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Documenta os cenários automatizados de {@code MusaFitFeatureTest}. */
class MusaFitFeatureTest {

	private static final Instant NOW = Instant.parse("2026-09-08T10:00:00Z");
	private static final UUID ACTOR = UUID.randomUUID();

	/** Verifica o comportamento descrito pelo cenário {@code publishesOrdersAndLimitsEffectiveFeatures}. */
	@Test
	void publishesOrdersAndLimitsEffectiveFeatures() {
		MusaFitFeature second = feature(UUID.randomUUID(), 1);
		MusaFitFeature first = feature(UUID.randomUUID(), 0);
		MusaFitFeature future = feature(UUID.randomUUID(), 2);
		second.publish(null, null, ACTOR, NOW.plusSeconds(1));
		first.publish(null, null, ACTOR, NOW.plusSeconds(1));
		future.publish(NOW.plusSeconds(20), null, ACTOR, NOW.plusSeconds(1));

		List<MusaFitFeature> selected = MusaFitFeature.publicOrder(
				List.of(second, future, first), NOW.plusSeconds(2), 1);

		assertEquals(List.of(first), selected);
		assertFalse(future.effectivelyPublishedAt(NOW.plusSeconds(2)));
		assertTrue(future.effectivelyPublishedAt(NOW.plusSeconds(20)));
	}

	/** Verifica o comportamento descrito pelo cenário {@code enforcesUniqueNonArchivedPositionsAndAccessibleImages}. */
	@Test
	void enforcesUniqueNonArchivedPositionsAndAccessibleImages() {
		MusaFitFeature first = feature(UUID.randomUUID(), 0);
		MusaFitFeature duplicate = feature(UUID.randomUUID(), 0);

		assertThrows(DomainValidationException.class,
				() -> MusaFitFeature.validateActivePositions(List.of(first, duplicate)));
		assertThrows(DomainValidationException.class,
				() -> MusaFitFeature.create(UUID.randomUUID(), "Musa", "Ana", null, null,
						UUID.randomUUID(), null, null, false, FocalPoint.centered(),
						ContentLink.none(), 0, ACTOR, NOW));
	}

	/** Verifica publicação, arquivamento, desarquivamento e as regras de exclusão. */
	@Test
	void followsStrictLifecycleAndRequiresArchivingBeforeDeletingPublishedContent() {
		MusaFitFeature feature = feature(UUID.randomUUID(), 0);
		feature.requireDeletable();
		assertThrows(ContentPublicationStateException.class,
				() -> feature.archive(ACTOR, NOW.plusSeconds(1)));

		feature.publish(null, null, ACTOR, NOW.plusSeconds(1));
		assertThrows(ContentPublicationStateException.class, feature::requireDeletable);
		assertTrue(feature.archive(ACTOR, NOW.plusSeconds(2)));
		assertFalse(feature.archive(ACTOR, NOW.plusSeconds(3)));
		feature.requireDeletable();
		feature.unarchive(3, ACTOR, NOW.plusSeconds(4));
		assertEquals(com.spacefit.storefrontcontent.domain.PublicationStatus.DRAFT, feature.status());
		assertEquals(3, feature.position());
		assertThrows(ContentPublicationStateException.class,
				() -> feature.unarchive(4, ACTOR, NOW.plusSeconds(5)));
	}

	/** Verifica o comportamento descrito pelo cenário {@code feature}. */
	private static MusaFitFeature feature(UUID id, int position) {
		return MusaFitFeature.create(id, "Musa Ana", "Ana", "Atleta", "Minha força",
				UUID.randomUUID(), null, "Ana treinando", false, FocalPoint.centered(),
				ContentLink.none(), position, ACTOR, NOW);
	}
}
