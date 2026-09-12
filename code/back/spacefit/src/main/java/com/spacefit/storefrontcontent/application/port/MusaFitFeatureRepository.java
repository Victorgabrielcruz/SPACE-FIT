package com.spacefit.storefrontcontent.application.port;

import com.spacefit.storefrontcontent.domain.musafit.MusaFitFeature;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;

/** Define a porta de persistência para {@code MusaFitFeatureRepository} sem acoplar a aplicação à tecnologia de banco. */
public interface MusaFitFeatureRepository {

	/** Busca os dados solicitados conforme o contrato da porta. */
	Optional<MusaFitFeature> findById(UUID id);

	/** Busca o agregado com bloqueio de escrita para uma mutação transacional. */
	Optional<MusaFitFeature> findByIdForUpdate(UUID id);

	/** Busca os dados solicitados conforme o contrato da porta. */
	List<MusaFitFeature> findAll();

	/** Busca os dados solicitados conforme o contrato da porta. */
	List<MusaFitFeature> findEffectiveAt(Instant referenceTime, int limit);

	/** Busca os dados solicitados conforme o contrato da porta. */
	List<MusaFitFeature> findPreviewCandidates(int limit);

	/** Busca o agregado com bloqueio de escrita para uma mutação transacional. */
	List<MusaFitFeature> findAllForUpdate();

	/** Persiste o agregado e devolve a versão efetivamente armazenada. */
	MusaFitFeature save(MusaFitFeature feature);

	/** Remove definitivamente o destaque informado. */
	void delete(MusaFitFeature feature);

	/** Executa a operação de aplicação {@code reorderInTwoPhases} conforme o contrato desta classe. */
	List<MusaFitFeature> reorderInTwoPhases(List<MusaFitFeature> features);

	/** Remove vínculos para um produto excluído e invalida a home afetada. */
	int removeProductLinks(UUID productId, UUID actorId, Instant now);

	/** Executa a operação de aplicação {@code removeCategoryLinks} conforme o contrato desta classe. */
	int removeCategoryLinks(UUID categoryId, UUID actorId, Instant now);
}
