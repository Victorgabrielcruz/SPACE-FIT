package com.spacefit.storefrontcontent.application.port;

import com.spacefit.storefrontcontent.domain.media.StorefrontMedia;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StorefrontMediaRepository {

	Optional<StorefrontMedia> findById(UUID id);

	List<StorefrontMedia> findAll();

	StorefrontMedia save(StorefrontMedia media);

	boolean isReferenced(UUID mediaId);

	void delete(StorefrontMedia media);
}
