package com.spacefit.storefrontcontent.application.port;

import com.spacefit.storefrontcontent.domain.hero.HeroBanner;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HeroBannerRepository {

	Optional<HeroBanner> findById(UUID id);

	Optional<HeroBanner> findByIdForUpdate(UUID id);

	List<HeroBanner> findAll();

	HeroBanner save(HeroBanner hero);
}
