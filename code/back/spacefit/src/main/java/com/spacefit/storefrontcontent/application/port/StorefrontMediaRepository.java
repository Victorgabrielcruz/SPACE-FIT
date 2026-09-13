package com.spacefit.storefrontcontent.application.port;

import com.spacefit.storefrontcontent.domain.media.StorefrontMedia;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;

/** Define a porta de persistência para {@code StorefrontMediaRepository} sem acoplar a aplicação à tecnologia de banco. */
public interface StorefrontMediaRepository {

	/** Busca os dados solicitados conforme o contrato da porta. */
	Optional<StorefrontMedia> findById(UUID id);

	/** Busca os dados solicitados conforme o contrato da porta. */
	List<StorefrontMedia> findAll();

	/** Persiste o agregado e devolve a versão efetivamente armazenada. */
	StorefrontMedia save(StorefrontMedia media);

	/** Indica se a mídia é referenciada por algum conteúdo editorial. */
	boolean isReferenced(UUID mediaId);

	/** Indica se a mídia é usada por conteúdo efetivamente público no instante informado. */
	boolean isPubliclyReferenced(UUID mediaId, Instant referenceTime);

	/** Remove o agregado informado da persistência. */
	void delete(StorefrontMedia media);
}
