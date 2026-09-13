package com.spacefit.storefrontcontent.application.port;

import com.spacefit.storefrontcontent.domain.hero.HeroBanner;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;

/** Define a porta de persistência para {@code HeroBannerRepository} sem acoplar a aplicação à tecnologia de banco. */
public interface HeroBannerRepository {

	/** Busca os dados solicitados conforme o contrato da porta. */
	Optional<HeroBanner> findById(UUID id);

	/** Busca o agregado com bloqueio de escrita para uma mutação transacional. */
	Optional<HeroBanner> findByIdForUpdate(UUID id);

	/** Busca os dados solicitados conforme o contrato da porta. */
	List<HeroBanner> findAll();

	/** Busca os dados solicitados conforme o contrato da porta. */
	List<HeroBanner> findEffectiveAt(Instant referenceTime);

	/** Busca os dados solicitados conforme o contrato da porta. */
	List<HeroBanner> findPreviewCandidates();

	/** Persiste o agregado e devolve a versão efetivamente armazenada. */
	HeroBanner save(HeroBanner hero);

	/** Remove vínculos para um produto excluído e invalida a home afetada. */
	int removeProductLinks(UUID productId, UUID actorId, Instant now);

	/** Executa a operação de aplicação {@code removeCategoryLinks} conforme o contrato desta classe. */
	int removeCategoryLinks(UUID categoryId, UUID actorId, Instant now);
}
