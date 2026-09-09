package com.spacefit.storefrontcontent.application.port;

import com.spacefit.storefrontcontent.domain.musafit.MusaFitFeature;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MusaFitFeatureRepository {

	Optional<MusaFitFeature> findById(UUID id);

	Optional<MusaFitFeature> findByIdForUpdate(UUID id);

	List<MusaFitFeature> findAll();

	List<MusaFitFeature> findAllForUpdate();

	MusaFitFeature save(MusaFitFeature feature);

	List<MusaFitFeature> reorderInTwoPhases(List<MusaFitFeature> features);
}
