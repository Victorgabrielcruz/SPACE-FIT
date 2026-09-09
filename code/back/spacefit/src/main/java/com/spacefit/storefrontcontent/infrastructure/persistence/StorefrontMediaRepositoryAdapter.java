package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.application.port.StorefrontMediaRepository;
import com.spacefit.storefrontcontent.domain.media.StorefrontMedia;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class StorefrontMediaRepositoryAdapter implements StorefrontMediaRepository {

	private final SpringDataStorefrontMediaRepository media;
	StorefrontMediaRepositoryAdapter(SpringDataStorefrontMediaRepository media) { this.media = media; }

	@Override public Optional<StorefrontMedia> findById(UUID id) { return media.findById(id).map(StorefrontContentPersistenceMapper::media); }
	@Override public List<StorefrontMedia> findAll() { return media.findAll().stream().map(StorefrontContentPersistenceMapper::media).sorted(Comparator.comparing(StorefrontMedia::createdAt).reversed()).toList(); }
	@Override public StorefrontMedia save(StorefrontMedia value) { return StorefrontContentPersistenceMapper.media(media.saveAndFlush(new StorefrontMediaEntity(value))); }
	@Override public boolean isReferenced(UUID mediaId) { return media.isReferenced(mediaId); }
	@Override public boolean isPubliclyReferenced(UUID mediaId, Instant referenceTime) {
		return media.isPubliclyReferenced(mediaId, referenceTime);
	}
	@Override public void delete(StorefrontMedia value) { media.deleteById(value.id()); media.flush(); }
}
