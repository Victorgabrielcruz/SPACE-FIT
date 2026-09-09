package com.spacefit.storefrontcontent.application;

import com.spacefit.catalog.CatalogStorefrontApi;
import com.spacefit.catalog.StorefrontProductView;
import com.spacefit.storefrontcontent.application.command.HeroDraftCommand;
import com.spacefit.storefrontcontent.application.command.PublicationCommand;
import com.spacefit.storefrontcontent.application.port.AfterCommitExecutor;
import com.spacefit.storefrontcontent.application.port.HeroBannerRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontContentIdGenerator;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import com.spacefit.storefrontcontent.application.port.StorefrontMediaRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontTechnicalContext;
import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.PublicationStatus;
import com.spacefit.storefrontcontent.domain.hero.HeroBanner;
import com.spacefit.storefrontcontent.domain.media.StorefrontMedia;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HeroApplicationServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-08T15:00:00Z");
	private static final UUID ACTOR = UUID.randomUUID();
	private static final UUID CORRELATION = UUID.randomUUID();

	@Test
	void createsDraftWithTechnicalActorAndExistingMedia() {
		Fixture fixture = new Fixture();
		when(fixture.media.findById(fixture.mediaId)).thenReturn(Optional.of(media(fixture.mediaId)));
		when(fixture.heroes.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

		var result = fixture.service.createDraft(command(ContentLink.none(), fixture.mediaId));

		assertEquals(PublicationStatus.DRAFT, result.status());
		assertEquals(ACTOR, result.createdBy());
		verify(fixture.heroes).save(any(HeroBanner.class));
	}

	@Test
	void publishingRevalidatesVersionMediaAndCatalogThenInvalidatesOnlyAfterCommit() {
		Fixture fixture = new Fixture();
		UUID productId = UUID.randomUUID();
		HeroBanner hero = HeroBanner.create(fixture.heroId, "Hero", null, "Title", null,
				fixture.mediaId, null, "Alt", false, FocalPoint.centered(),
				ContentLink.product(productId, "Comprar"), 1, ACTOR, NOW);
		when(fixture.heroes.findByIdForUpdate(fixture.heroId)).thenReturn(Optional.of(hero));
		when(fixture.heroes.save(hero)).thenReturn(hero);
		when(fixture.media.findById(fixture.mediaId)).thenReturn(Optional.of(media(fixture.mediaId)));
		when(fixture.catalog.getPublicProductsByIds(List.of(productId), NOW))
				.thenReturn(List.of(product(productId)));

		var result = fixture.service.publish(fixture.heroId, new PublicationCommand(0, null, null));

		assertEquals(PublicationStatus.PUBLISHED, result.status());
		verify(fixture.cache, never()).invalidate(any());
		fixture.afterCommit.run();
		verify(fixture.cache).invalidate(CORRELATION);
	}

	@Test
	void rejectsStaleVersionBeforeCallingCatalog() {
		Fixture fixture = new Fixture();
		HeroBanner hero = HeroBanner.restore(fixture.heroId, "Hero", null, "Title", null,
				fixture.mediaId, null, "Alt", false, FocalPoint.centered(), ContentLink.none(),
				PublicationStatus.DRAFT, null, null, 0, 3, NOW, NOW, ACTOR, ACTOR);
		when(fixture.heroes.findByIdForUpdate(fixture.heroId)).thenReturn(Optional.of(hero));

		assertThrows(ContentVersionConflictException.class,
				() -> fixture.service.publish(fixture.heroId, new PublicationCommand(2, null, null)));

		verify(fixture.catalog, never()).getPublicProductsByIds(any(), any());
		verify(fixture.heroes, never()).save(any());
	}

	private static HeroDraftCommand command(ContentLink link, UUID mediaId) {
		return new HeroDraftCommand("Hero", null, "Title", null, mediaId, null,
				"Alt", false, FocalPoint.centered(), link, 1);
	}

	private static StorefrontMedia media(UUID id) {
		return StorefrontMedia.create(id, "opaque", "hero.png", "image/png", 10,
				10, 10, "a".repeat(64), NOW, ACTOR);
	}

	private static StorefrontProductView product(UUID id) {
		return new StorefrontProductView(id, UUID.randomUUID(), "Product", null, null,
				BigDecimal.TEN, null, false, List.of(), List.of(), List.of());
	}

	private static final class Fixture {
		private final UUID heroId = UUID.randomUUID();
		private final UUID mediaId = UUID.randomUUID();
		private final HeroBannerRepository heroes = mock(HeroBannerRepository.class);
		private final StorefrontMediaRepository media = mock(StorefrontMediaRepository.class);
		private final CatalogStorefrontApi catalog = mock(CatalogStorefrontApi.class);
		private final StorefrontContentIdGenerator ids = mock(StorefrontContentIdGenerator.class);
		private final StorefrontTechnicalContext context = mock(StorefrontTechnicalContext.class);
		private final StorefrontHomeCache cache = mock(StorefrontHomeCache.class);
		private final CapturingAfterCommit afterCommit = new CapturingAfterCommit();
		private final HeroApplicationService service;

		private Fixture() {
			when(ids.generate()).thenReturn(heroId);
			when(context.requireActorId()).thenReturn(ACTOR);
			when(context.correlationId()).thenReturn(CORRELATION);
			service = new HeroApplicationService(heroes, media, catalog, ids, context, cache,
					afterCommit, Clock.fixed(NOW, ZoneOffset.UTC));
		}
	}

	private static final class CapturingAfterCommit implements AfterCommitExecutor {
		private Runnable action;
		@Override public void execute(Runnable action) { this.action = action; }
		private void run() { action.run(); }
	}
}
