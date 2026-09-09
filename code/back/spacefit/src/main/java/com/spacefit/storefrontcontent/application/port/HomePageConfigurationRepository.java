package com.spacefit.storefrontcontent.application.port;

import com.spacefit.storefrontcontent.domain.home.HomePageConfiguration;

import java.util.Optional;

public interface HomePageConfigurationRepository {

	Optional<HomePageConfiguration> findCurrent();

	Optional<HomePageConfiguration> findCurrentForUpdate();

	HomePageConfiguration save(HomePageConfiguration configuration);
}
