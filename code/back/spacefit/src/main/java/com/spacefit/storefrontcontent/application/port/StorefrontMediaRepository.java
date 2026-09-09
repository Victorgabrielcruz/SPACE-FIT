package com.spacefit.storefrontcontent.application.port;

import com.spacefit.storefrontcontent.domain.media.StorefrontMedia;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;

public interface StorefrontMediaRepository {

	Optional<StorefrontMedia> findById(UUID id);

	List<StorefrontMedia> findAll();

	StorefrontMedia save(StorefrontMedia media);

	boolean isReferenced(UUID mediaId);

	boolean isPubliclyReferenced(UUID mediaId, Instant referenceTime);

	void delete(StorefrontMedia media);
}
