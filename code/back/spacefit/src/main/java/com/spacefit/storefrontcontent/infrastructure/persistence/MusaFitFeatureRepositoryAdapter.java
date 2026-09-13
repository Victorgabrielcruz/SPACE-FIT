package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.application.ContentVersionConflictException;
import com.spacefit.storefrontcontent.application.port.MusaFitFeatureRepository;
import com.spacefit.storefrontcontent.domain.PublicationStatus;
import com.spacefit.storefrontcontent.domain.musafit.MusaFitFeature;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Adapta a porta de persistência de {@code MusaFitFeatureRepositoryAdapter} aos repositórios Spring Data internos. */
@Repository
class MusaFitFeatureRepositoryAdapter implements MusaFitFeatureRepository {

	private final SpringDataMusaFitRepository features;
	/** Inicializa o adapter com as dependências técnicas necessárias. */
	MusaFitFeatureRepositoryAdapter(SpringDataMusaFitRepository features) { this.features = features; }

	/** {@inheritDoc} */
	@Override public Optional<MusaFitFeature> findById(UUID id) { return features.findById(id).map(StorefrontContentPersistenceMapper::musa); }
	/** {@inheritDoc} */
	@Override public Optional<MusaFitFeature> findByIdForUpdate(UUID id) { return features.findByIdForUpdate(id).map(StorefrontContentPersistenceMapper::musa); }
	/** {@inheritDoc} */
	@Override public List<MusaFitFeature> findAll() { return features.findAll().stream().map(StorefrontContentPersistenceMapper::musa).toList(); }
	/** {@inheritDoc} */
	@Override public List<MusaFitFeature> findAllForUpdate() { return features.findAllForUpdate().stream().map(StorefrontContentPersistenceMapper::musa).toList(); }
	/** {@inheritDoc} */
	@Override public List<MusaFitFeature> findEffectiveAt(Instant at, int limit) { return features.findEffectiveAt(PublicationStatus.PUBLISHED, at, PageRequest.of(0, limit)).stream().map(StorefrontContentPersistenceMapper::musa).toList(); }
	/** {@inheritDoc} */
	@Override public List<MusaFitFeature> findPreviewCandidates(int limit) { return features.findPreviewCandidates(PublicationStatus.ARCHIVED, PageRequest.of(0, limit)).stream().map(StorefrontContentPersistenceMapper::musa).toList(); }

	/** {@inheritDoc} */
	@Override
	public MusaFitFeature save(MusaFitFeature feature) {
		try {
			MusaFitFeatureEntity entity = features.findById(feature.id()).orElseGet(() -> new MusaFitFeatureEntity(feature));
			entity.apply(feature);
			return StorefrontContentPersistenceMapper.musa(features.saveAndFlush(entity));
		} catch (OptimisticLockingFailureException conflict) {
			throw new ContentVersionConflictException();
		}
	}

	/** {@inheritDoc} */
	@Override
	public void delete(MusaFitFeature feature) {
		features.deleteById(feature.id());
		features.flush();
	}

	/** {@inheritDoc} */
	@Override
	public List<MusaFitFeature> reorderInTwoPhases(List<MusaFitFeature> ordered) {
		try {
			List<MusaFitFeatureEntity> entities = features.findAllForUpdate();
			for (int index = 0; index < entities.size(); index++) {
				if (entities.get(index).status() != PublicationStatus.ARCHIVED) {
					entities.get(index).temporaryPosition(Integer.MAX_VALUE - index);
				}
			}
			features.saveAllAndFlush(entities);
			Map<UUID, MusaFitFeature> byId = new HashMap<>();
			ordered.forEach(feature -> byId.put(feature.id(), feature));
			entities.forEach(entity -> entity.apply(byId.get(entity.id())));
			return features.saveAllAndFlush(entities).stream()
					.map(StorefrontContentPersistenceMapper::musa).toList();
		} catch (OptimisticLockingFailureException conflict) {
			throw new ContentVersionConflictException();
		}
	}

	/** {@inheritDoc} */
	@Override
	public int removeProductLinks(UUID productId, UUID actorId, Instant now) {
		return features.removeProductLinks(productId, actorId, now);
	}

	/** {@inheritDoc} */
	@Override
	public int removeCategoryLinks(UUID categoryId, UUID actorId, Instant now) {
		return features.removeCategoryLinks(categoryId, actorId, now);
	}
}
