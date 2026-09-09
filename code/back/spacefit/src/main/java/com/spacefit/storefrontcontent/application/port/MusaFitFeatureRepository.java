package com.spacefit.storefrontcontent.application.port;

import com.spacefit.storefrontcontent.domain.musafit.MusaFitFeature;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;

public interface MusaFitFeatureRepository {

	Optional<MusaFitFeature> findById(UUID id);

	Optional<MusaFitFeature> findByIdForUpdate(UUID id);

	List<MusaFitFeature> findAll();

	List<MusaFitFeature> findEffectiveAt(Instant referenceTime, int limit);

	List<MusaFitFeature> findPreviewCandidates(int limit);

	List<MusaFitFeature> findAllForUpdate();

	MusaFitFeature save(MusaFitFeature feature);

	List<MusaFitFeature> reorderInTwoPhases(List<MusaFitFeature> features);

	int removeProductLinks(UUID productId, UUID actorId, Instant now);

	int removeCategoryLinks(UUID categoryId, UUID actorId, Instant now);
}
