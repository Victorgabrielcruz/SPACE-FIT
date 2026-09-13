package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.application.ContentVersionConflictException;
import com.spacefit.storefrontcontent.application.port.HomePageConfigurationRepository;
import com.spacefit.storefrontcontent.domain.home.HomePageConfiguration;
import com.spacefit.storefrontcontent.domain.home.HomeSection;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Adapta a porta de persistência de {@code HomePageConfigurationRepositoryAdapter} aos repositórios Spring Data internos. */
@Repository
class HomePageConfigurationRepositoryAdapter implements HomePageConfigurationRepository {

	private final SpringDataHomeRepository homes;
	private final SpringDataHomeSectionRepository sections;

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	HomePageConfigurationRepositoryAdapter(SpringDataHomeRepository homes,
			SpringDataHomeSectionRepository sections) {
		this.homes = homes;
		this.sections = sections;
	}

	/** {@inheritDoc} */
	@Override
	public Optional<HomePageConfiguration> findCurrent() {
		return homes.findByLogicalKey(HomePageConfiguration.LOGICAL_KEY).map(this::map);
	}

	/** {@inheritDoc} */
	@Override
	public Optional<HomePageConfiguration> findCurrentForUpdate() {
		return homes.findByLogicalKeyForUpdate(HomePageConfiguration.LOGICAL_KEY).map(this::map);
	}

	/** {@inheritDoc} */
	@Override
	public HomePageConfiguration save(HomePageConfiguration home) {
		try {
			HomePageConfigurationEntity entity = homes.findById(home.id())
					.orElseGet(() -> new HomePageConfigurationEntity(home));
			List<HomeSectionEntity> existing = sections.findByHomePageIdOrderByPositionAscIdAsc(home.id());
			for (int index = 0; index < existing.size(); index++) {
				existing.get(index).temporaryPosition(Integer.MAX_VALUE - index);
			}
			if (!existing.isEmpty()) sections.saveAllAndFlush(existing);

			Map<UUID, HomeSectionEntity> byId = new HashMap<>();
			existing.forEach(section -> byId.put(section.id(), section));
			List<HomeSectionEntity> desired = home.sections().stream().map(section -> upsert(section, byId)).toList();
			Set<UUID> desiredIds = desired.stream().map(HomeSectionEntity::id).collect(Collectors.toSet());
			List<HomeSectionEntity> removed = existing.stream().filter(section -> !desiredIds.contains(section.id())).toList();
			if (!removed.isEmpty()) sections.deleteAll(removed);
			sections.saveAllAndFlush(desired);
			entity.apply(home);
			HomePageConfigurationEntity saved = homes.saveAndFlush(entity);
			return StorefrontContentPersistenceMapper.home(saved,
					sections.findByHomePageIdOrderByPositionAscIdAsc(saved.id()));
		} catch (OptimisticLockingFailureException conflict) {
			throw new ContentVersionConflictException();
		}
	}

	/** Executa a operação técnica {@code map} conforme o contrato do adapter. */
	private HomePageConfiguration map(HomePageConfigurationEntity entity) {
		return StorefrontContentPersistenceMapper.home(entity,
				sections.findByHomePageIdOrderByPositionAscIdAsc(entity.id()));
	}

	/** Executa a operação técnica {@code upsert} conforme o contrato do adapter. */
	private static HomeSectionEntity upsert(HomeSection section, Map<UUID, HomeSectionEntity> existing) {
		HomeSectionEntity entity = existing.get(section.id());
		if (entity == null) return new HomeSectionEntity(section);
		entity.apply(section);
		return entity;
	}
}
