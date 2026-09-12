package com.spacefit.storefrontcontent.application.port;

import com.spacefit.storefrontcontent.domain.home.HomePageConfiguration;

import java.util.Optional;

/** Define a porta de persistência para {@code HomePageConfigurationRepository} sem acoplar a aplicação à tecnologia de banco. */
public interface HomePageConfigurationRepository {

	/** Busca os dados solicitados conforme o contrato da porta. */
	Optional<HomePageConfiguration> findCurrent();

	/** Busca o agregado com bloqueio de escrita para uma mutação transacional. */
	Optional<HomePageConfiguration> findCurrentForUpdate();

	/** Persiste o agregado e devolve a versão efetivamente armazenada. */
	HomePageConfiguration save(HomePageConfiguration configuration);
}
