package com.spacefit.storefrontcontent.application;

import com.spacefit.storefrontcontent.application.port.HeroBannerRepository;
import com.spacefit.storefrontcontent.application.port.FeaturedCategorySlotRepository;
import com.spacefit.storefrontcontent.application.port.MusaFitFeatureRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

public class StorefrontProductRemovalService {
	private final HeroBannerRepository heroes;
	private final MusaFitFeatureRepository musaFit;
	private final FeaturedCategorySlotRepository featuredCategories;
	private final StorefrontHomeCache cache;

	public StorefrontProductRemovalService(HeroBannerRepository heroes, MusaFitFeatureRepository musaFit,
			FeaturedCategorySlotRepository featuredCategories, StorefrontHomeCache cache) {
		this.heroes = heroes;
		this.musaFit = musaFit;
		this.featuredCategories = featuredCategories;
		this.cache = cache;
	}

	@Transactional
	public void removeProductLinks(UUID productId, UUID actorId, UUID correlationId, Instant now) {
		heroes.removeProductLinks(productId, actorId, now);
		musaFit.removeProductLinks(productId, actorId, now);
		cache.invalidate(correlationId);
	}

	@Transactional
	public void removeCategoryReferences(UUID categoryId, UUID actorId, UUID correlationId, Instant now) {
		heroes.removeCategoryLinks(categoryId, actorId, now);
		musaFit.removeCategoryLinks(categoryId, actorId, now);
		featuredCategories.removeByCategoryId(categoryId);
		cache.invalidate(correlationId);
	}
}
