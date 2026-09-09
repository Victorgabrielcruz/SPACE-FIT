package com.spacefit.storefrontcontent.application.port;

import com.spacefit.storefrontcontent.domain.hero.HeroBanner;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;

public interface HeroBannerRepository {

	Optional<HeroBanner> findById(UUID id);

	Optional<HeroBanner> findByIdForUpdate(UUID id);

	List<HeroBanner> findAll();

	List<HeroBanner> findEffectiveAt(Instant referenceTime);

	List<HeroBanner> findPreviewCandidates();

	HeroBanner save(HeroBanner hero);

	int removeProductLinks(UUID productId, UUID actorId, Instant now);

	int removeCategoryLinks(UUID categoryId, UUID actorId, Instant now);
}
