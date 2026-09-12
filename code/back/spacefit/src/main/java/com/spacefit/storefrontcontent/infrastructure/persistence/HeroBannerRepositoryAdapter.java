package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.application.ContentVersionConflictException;
import com.spacefit.storefrontcontent.application.port.HeroBannerRepository;
import com.spacefit.storefrontcontent.domain.PublicationStatus;
import com.spacefit.storefrontcontent.domain.hero.HeroBanner;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adapta a porta de persistência de {@code HeroBannerRepositoryAdapter} aos repositórios Spring Data internos. */
@Repository
class HeroBannerRepositoryAdapter implements HeroBannerRepository {

	private final SpringDataHeroRepository heroes;
	/** Inicializa o adapter com as dependências técnicas necessárias. */
	HeroBannerRepositoryAdapter(SpringDataHeroRepository heroes) { this.heroes = heroes; }

	/** {@inheritDoc} */
	@Override public Optional<HeroBanner> findById(UUID id) { return heroes.findById(id).map(StorefrontContentPersistenceMapper::hero); }
	/** {@inheritDoc} */
	@Override public Optional<HeroBanner> findByIdForUpdate(UUID id) { return heroes.findByIdForUpdate(id).map(StorefrontContentPersistenceMapper::hero); }
	/** {@inheritDoc} */
	@Override public List<HeroBanner> findAll() { return heroes.findAll().stream().map(StorefrontContentPersistenceMapper::hero).toList(); }
	/** {@inheritDoc} */
	@Override public List<HeroBanner> findEffectiveAt(Instant at) { return heroes.findEffectiveAt(PublicationStatus.PUBLISHED, at).stream().map(StorefrontContentPersistenceMapper::hero).toList(); }
	/** {@inheritDoc} */
	@Override public List<HeroBanner> findPreviewCandidates() { return heroes.findPreviewCandidates(PublicationStatus.ARCHIVED).stream().map(StorefrontContentPersistenceMapper::hero).toList(); }

	/** {@inheritDoc} */
	@Override
	public HeroBanner save(HeroBanner hero) {
		try {
			HeroBannerEntity entity = heroes.findById(hero.id()).orElseGet(() -> new HeroBannerEntity(hero));
			entity.apply(hero);
			return StorefrontContentPersistenceMapper.hero(heroes.saveAndFlush(entity));
		} catch (OptimisticLockingFailureException conflict) {
			throw new ContentVersionConflictException();
		}
	}

	/** {@inheritDoc} */
	@Override
	public int removeProductLinks(UUID productId, UUID actorId, Instant now) {
		return heroes.removeProductLinks(productId, actorId, now);
	}

	/** {@inheritDoc} */
	@Override
	public int removeCategoryLinks(UUID categoryId, UUID actorId, Instant now) {
		return heroes.removeCategoryLinks(categoryId, actorId, now);
	}
}
