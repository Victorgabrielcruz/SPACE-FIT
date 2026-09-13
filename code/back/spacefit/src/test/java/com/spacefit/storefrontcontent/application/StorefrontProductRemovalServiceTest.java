package com.spacefit.storefrontcontent.application;

import com.spacefit.storefrontcontent.application.port.FeaturedCategorySlotRepository;
import com.spacefit.storefrontcontent.application.port.HeroBannerRepository;
import com.spacefit.storefrontcontent.application.port.MusaFitFeatureRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** Documenta os cenários automatizados de {@code StorefrontProductRemovalServiceTest}. */
class StorefrontProductRemovalServiceTest {

	/** Verifica o comportamento descrito pelo cenário {@code removesEveryStorefrontReferenceToADelistedCategory}. */
	@Test
	void removesEveryStorefrontReferenceToADelistedCategory() {
		HeroBannerRepository heroes = mock(HeroBannerRepository.class);
		MusaFitFeatureRepository musaFit = mock(MusaFitFeatureRepository.class);
		FeaturedCategorySlotRepository featured = mock(FeaturedCategorySlotRepository.class);
		StorefrontHomeCache cache = mock(StorefrontHomeCache.class);
		StorefrontProductRemovalService service = new StorefrontProductRemovalService(heroes, musaFit, featured, cache);
		UUID categoryId = UUID.randomUUID();
		UUID actorId = UUID.randomUUID();
		UUID correlationId = UUID.randomUUID();
		Instant now = Instant.parse("2026-09-09T18:00:00Z");

		service.removeCategoryReferences(categoryId, actorId, correlationId, now);

		verify(heroes).removeCategoryLinks(categoryId, actorId, now);
		verify(musaFit).removeCategoryLinks(categoryId, actorId, now);
		verify(featured).removeByCategoryId(categoryId);
		verify(cache).invalidate(correlationId);
	}
}
