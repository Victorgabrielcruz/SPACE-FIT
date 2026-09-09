package com.spacefit.storefrontcontent.application;

import com.spacefit.catalog.CatalogStorefrontApi;
import com.spacefit.catalog.NewArrivalsSelectionWindow;
import com.spacefit.catalog.NewArrivalsView;
import com.spacefit.catalog.StorefrontCategoryView;
import com.spacefit.catalog.StorefrontProductView;
import com.spacefit.storefrontcontent.application.command.SetFeaturedCategoriesCommand;
import com.spacefit.storefrontcontent.application.model.StorefrontHomeView;
import com.spacefit.storefrontcontent.application.port.AfterCommitExecutor;
import com.spacefit.storefrontcontent.application.port.FeaturedCategorySlotRepository;
import com.spacefit.storefrontcontent.application.port.HeroBannerRepository;
import com.spacefit.storefrontcontent.application.port.HomePageConfigurationRepository;
import com.spacefit.storefrontcontent.application.port.MusaFitFeatureRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontContentIdGenerator;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import com.spacefit.storefrontcontent.application.port.StorefrontTechnicalContext;
import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.categoryspotlight.FeaturedCategorySlot;
import com.spacefit.storefrontcontent.domain.hero.HeroBanner;
import com.spacefit.storefrontcontent.domain.home.HomePageConfiguration;
import com.spacefit.storefrontcontent.domain.home.HomeSection;
import com.spacefit.storefrontcontent.domain.home.HomeSectionType;
import com.spacefit.storefrontcontent.domain.musafit.MusaFitFeature;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StorefrontHomeApplicationServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-08T15:00:00Z");
	private static final UUID ACTOR = UUID.randomUUID();
	private static final UUID CORRELATION = UUID.randomUUID();

	@Test
	void composesPublicHomeWithBatchCatalogLookupsAndOmitsInactiveReferences() {
		Fixture fixture = new Fixture();
		UUID productId = UUID.randomUUID();
		UUID categoryId = UUID.randomUUID();
		UUID inactiveCategoryId = UUID.randomUUID();
		HeroBanner hero = hero(ContentLink.product(productId, "Comprar"), 1);
		hero.publish(null, null, ACTOR, NOW);
		MusaFitFeature musa = musa(ContentLink.category(categoryId, "Ver coleção"));
		musa.publish(null, null, ACTOR, NOW);
		when(fixture.heroes.findEffectiveAt(NOW)).thenReturn(List.of(hero));
		when(fixture.musaFit.findEffectiveAt(NOW,
				StorefrontHomeApplicationService.DEFAULT_MUSA_FIT_LIMIT)).thenReturn(List.of(musa));
		when(fixture.slots.findByHomePageId(fixture.home.id())).thenReturn(List.of(
				FeaturedCategorySlot.create(UUID.randomUUID(), fixture.home.id(), categoryId, 0, NOW),
				FeaturedCategorySlot.create(UUID.randomUUID(), fixture.home.id(), inactiveCategoryId, 1, NOW)));
		when(fixture.catalog.getPublicProductsByIds(any(), eq(NOW)))
				.thenReturn(List.of(product(productId)));
		when(fixture.catalog.getPublicCategoriesByIds(any()))
				.thenReturn(List.of(category(categoryId)));
		when(fixture.catalog.getNewArrivals(8, NOW)).thenReturn(new NewArrivalsView(
				"Lançamentos da Semana", NewArrivalsSelectionWindow.LAST_7_DAYS, List.of(product(productId))));

		StorefrontHomeView result = fixture.service.getPublicStorefrontHome();

		assertEquals(4, result.sections().size());
		var heroPayload = (StorefrontHomeView.HeroPayload) result.sections().get(0).payload();
		assertEquals("/products/" + productId, heroPayload.hero().cta().href());
		var categories = (StorefrontHomeView.FeaturedCategoriesPayload) result.sections().get(1).payload();
		assertEquals(List.of(categoryId), categories.categories().stream().map(StorefrontCategoryView::id).toList());
		var musaPayload = (StorefrontHomeView.MusaFitPayload) result.sections().get(3).payload();
		assertEquals("/categories/" + categoryId, musaPayload.features().getFirst().cta().href());

		ArgumentCaptor<Collection<UUID>> categoriesBatch = ArgumentCaptor.forClass(Collection.class);
		verify(fixture.catalog).getPublicCategoriesByIds(categoriesBatch.capture());
		assertEquals(java.util.Set.of(categoryId, inactiveCategoryId), java.util.Set.copyOf(categoriesBatch.getValue()));
	}

	@Test
	void degradesOnlyUnavailableCatalogProjectionAndWarnsInPreview() {
		Fixture fixture = new Fixture();
		UUID productId = UUID.randomUUID();
		HeroBanner first = hero(ContentLink.product(productId, "Comprar"), 3);
		HeroBanner second = hero(ContentLink.none(), 2);
		first.publish(null, null, ACTOR, NOW);
		second.publish(null, null, ACTOR, NOW);
		when(fixture.heroes.findPreviewCandidates()).thenReturn(List.of(first, second));
		when(fixture.musaFit.findPreviewCandidates(
				StorefrontHomeApplicationService.DEFAULT_MUSA_FIT_LIMIT)).thenReturn(List.of());
		when(fixture.catalog.getPublicProductsByIds(any(), eq(NOW)))
				.thenThrow(new IllegalStateException("catalog unavailable"));
		when(fixture.catalog.getNewArrivals(8, NOW)).thenReturn(new NewArrivalsView(
				"Lançamentos", NewArrivalsSelectionWindow.LATEST, List.of()));

		StorefrontHomeView result = fixture.service.getStorefrontHomePreview(NOW);

		assertTrue(result.preview());
		assertTrue(result.warnings().stream().anyMatch(warning -> warning.code().equals("OVERLAPPING_HERO")));
		assertTrue(result.warnings().stream().anyMatch(warning -> warning.code().equals("INACTIVE_CATALOG_REFERENCE")));
		var heroPayload = (StorefrontHomeView.HeroPayload) result.sections().getFirst().payload();
		assertNull(heroPayload.hero().cta());
	}

	@Test
	void replacesFeaturedCategoriesAtomicallyAndInvalidatesAfterCommit() {
		Fixture fixture = new Fixture();
		UUID firstCategory = UUID.randomUUID();
		UUID secondCategory = UUID.randomUUID();
		UUID existingSlotId = UUID.randomUUID();
		FeaturedCategorySlot existing = FeaturedCategorySlot.create(
				existingSlotId, fixture.home.id(), firstCategory, 0, NOW.minusSeconds(1));
		when(fixture.homes.findCurrentForUpdate()).thenReturn(Optional.of(fixture.home));
		when(fixture.homes.save(fixture.home)).thenReturn(fixture.home);
		when(fixture.slots.findByHomePageIdForUpdate(fixture.home.id())).thenReturn(List.of(existing));
		when(fixture.catalog.getPublicCategoriesByIds(List.of(firstCategory, secondCategory)))
				.thenReturn(List.of(category(firstCategory), category(secondCategory)));
		when(fixture.ids.generate()).thenReturn(UUID.randomUUID());
		when(fixture.slots.replace(eq(fixture.home.id()), any())).thenAnswer(invocation -> invocation.getArgument(1));

		var result = fixture.service.setFeaturedCategories(
				new SetFeaturedCategoriesCommand(0, List.of(firstCategory, secondCategory)));

		assertEquals(existingSlotId, result.featuredCategories().getFirst().slotId());
		verify(fixture.cache, never()).invalidate(any());
		fixture.afterCommit.run();
		verify(fixture.cache).invalidate(CORRELATION);
	}

	private static HeroBanner hero(ContentLink link, int priority) {
		return HeroBanner.create(UUID.randomUUID(), "Hero", null, "Title", null,
				UUID.randomUUID(), null, "Alt", false, FocalPoint.centered(), link,
				priority, ACTOR, NOW.minusSeconds(1));
	}

	private static MusaFitFeature musa(ContentLink link) {
		return MusaFitFeature.create(UUID.randomUUID(), "Musa", "Ana", null, null,
				UUID.randomUUID(), null, "Alt", false, FocalPoint.centered(), link,
				0, ACTOR, NOW.minusSeconds(1));
	}

	private static StorefrontProductView product(UUID id) {
		return new StorefrontProductView(id, UUID.randomUUID(), "Product", null, null,
				BigDecimal.TEN, null, false, List.of(), List.of(), List.of());
	}

	private static StorefrontCategoryView category(UUID id) {
		return new StorefrontCategoryView(id, "Category", "/categories/" + id, null);
	}

	private static final class Fixture {
		private final HomePageConfigurationRepository homes = mock(HomePageConfigurationRepository.class);
		private final HeroBannerRepository heroes = mock(HeroBannerRepository.class);
		private final MusaFitFeatureRepository musaFit = mock(MusaFitFeatureRepository.class);
		private final FeaturedCategorySlotRepository slots = mock(FeaturedCategorySlotRepository.class);
		private final CatalogStorefrontApi catalog = mock(CatalogStorefrontApi.class);
		private final StorefrontContentIdGenerator ids = mock(StorefrontContentIdGenerator.class);
		private final StorefrontTechnicalContext context = mock(StorefrontTechnicalContext.class);
		private final StorefrontHomeCache cache = mock(StorefrontHomeCache.class);
		private final CapturingAfterCommit afterCommit = new CapturingAfterCommit();
		private final HomePageConfiguration home;
		private final StorefrontHomeApplicationService service;

		private Fixture() {
			UUID homeId = UUID.randomUUID();
			home = HomePageConfiguration.create(homeId, List.of(
					HomeSection.create(UUID.randomUUID(), homeId, HomeSectionType.HERO, "Hero", true, 0),
					HomeSection.create(UUID.randomUUID(), homeId, HomeSectionType.FEATURED_CATEGORIES,
							"Categories", true, 1),
					HomeSection.create(UUID.randomUUID(), homeId, HomeSectionType.NEW_ARRIVALS,
							"New", true, 2),
					HomeSection.create(UUID.randomUUID(), homeId, HomeSectionType.MUSA_FIT, "Musa", true, 3)),
					ACTOR, NOW.minusSeconds(10));
			when(homes.findCurrent()).thenReturn(Optional.of(home));
			when(heroes.findAll()).thenReturn(List.of());
			when(musaFit.findAll()).thenReturn(List.of());
			when(slots.findByHomePageId(home.id())).thenReturn(List.of());
			when(context.requireActorId()).thenReturn(ACTOR);
			when(context.correlationId()).thenReturn(CORRELATION);
			service = new StorefrontHomeApplicationService(homes, heroes, musaFit, slots, catalog,
					ids, context, cache, afterCommit, Clock.fixed(NOW, ZoneOffset.UTC));
		}
	}

	private static final class CapturingAfterCommit implements AfterCommitExecutor {
		private Runnable action;
		@Override public void execute(Runnable action) { this.action = action; }
		private void run() { action.run(); }
	}
}
