package com.spacefit.storefrontcontent.domain.home;

import com.spacefit.storefrontcontent.domain.DomainValidationException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Representa {@code HomePageConfiguration} e concentra as regras de negócio relacionadas no módulo de conteúdo da vitrine. */
public final class HomePageConfiguration {

	public static final String LOGICAL_KEY = "CURRENT";

	private final UUID id;
	private final Instant createdAt;
	private Instant updatedAt;
	private UUID updatedBy;
	private long version;
	private final List<HomeSection> sections;

	/** Inicializa {@code HomePageConfiguration} e valida as invariantes necessárias. */
	private HomePageConfiguration(UUID id, Instant createdAt, Instant updatedAt, UUID updatedBy,
			long version, Collection<HomeSection> sections) {
		this.id = Objects.requireNonNull(id, "Home page configuration id is required");
		this.createdAt = Objects.requireNonNull(createdAt, "Home page creation timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Home page update timestamp is required");
		this.updatedBy = Objects.requireNonNull(updatedBy, "Home page actor id is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Home page update timestamp cannot precede creation");
		}
		if (version < 0) {
			throw new DomainValidationException("Home page version cannot be negative");
		}
		this.version = version;
		this.sections = validateSections(sections);
	}

	/** Cria uma nova instância válida para iniciar seu ciclo de vida. */
	public static HomePageConfiguration create(UUID id, Collection<HomeSection> sections,
			UUID actorId, Instant now) {
		return new HomePageConfiguration(id, now, now, actorId, 0, sections);
	}

	/** Cria uma nova instância válida para iniciar seu ciclo de vida. */
	public static HomePageConfiguration create(UUID id, Collection<HomeSection> sections,
			Collection<HomePageConfiguration> existingConfigurations, UUID actorId, Instant now) {
		if (existingConfigurations == null) {
			throw new DomainValidationException("Existing home configurations are required");
		}
		if (existingConfigurations.stream().anyMatch(Objects::nonNull)) {
			throw new DomainValidationException("Only one current home page configuration is allowed");
		}
		return create(id, sections, actorId, now);
	}

	/** Reconstrói uma instância previamente persistida, reaplicando suas invariantes. */
	public static HomePageConfiguration restore(UUID id, Instant createdAt, Instant updatedAt,
			UUID updatedBy, long version, Collection<HomeSection> sections) {
		return new HomePageConfiguration(id, createdAt, updatedAt, updatedBy, version, sections);
	}

	/** Atualiza o estado da entidade após validar as regras de mutação. */
	public void updateSection(UUID sectionId, String title, boolean enabled, UUID actorId, Instant now) {
		HomeSection section = section(sectionId);
		String previousTitle = section.title();
		boolean previousEnabled = section.enabled();
		requireMutation(actorId, now);
		section.update(title, enabled);
		if (!Objects.equals(previousTitle, section.title()) || previousEnabled != enabled) {
			touch(actorId, now);
		}
	}

	/** Altera a posição do item preservando as invariantes de ordenação. */
	public void reorderSections(List<UUID> orderedSectionIds, UUID actorId, Instant now) {
		if (orderedSectionIds == null || orderedSectionIds.size() != sections.size()
				|| orderedSectionIds.stream().anyMatch(Objects::isNull)
				|| new HashSet<>(orderedSectionIds).size() != sections.size()) {
			throw new InvalidSectionOrderException("Section order must contain every section exactly once");
		}
		Set<UUID> currentIds = sections.stream().map(HomeSection::id)
				.collect(java.util.stream.Collectors.toUnmodifiableSet());
		if (!currentIds.equals(new HashSet<>(orderedSectionIds))) {
			throw new InvalidSectionOrderException("Section order contains an unknown section");
		}
		requireMutation(actorId, now);
		boolean changed = false;
		for (int index = 0; index < orderedSectionIds.size(); index++) {
			HomeSection section = section(orderedSectionIds.get(index));
			if (section.position() != index) {
				changed = true;
				section.reorder(index);
			}
		}
		if (changed) {
			touch(actorId, now);
		}
	}

	/** Executa a operação de domínio {@code section} preservando as invariantes do agregado. */
	public HomeSection section(UUID sectionId) {
		Objects.requireNonNull(sectionId, "Home section id is required");
		return sections.stream().filter(section -> section.id().equals(sectionId)).findFirst()
				.orElseThrow(() -> new DomainValidationException("Home section was not found"));
	}

	/** Executa a operação de domínio {@code markChanged} preservando as invariantes do agregado. */
	public void markChanged(UUID actorId, Instant now) {
		requireMutation(actorId, now);
		touch(actorId, now);
	}

	/** Valida as invariantes da operação e rejeita dados inconsistentes. */
	private ArrayList<HomeSection> validateSections(Collection<HomeSection> source) {
		if (source == null) {
			throw new DomainValidationException("Home sections are required");
		}
		ArrayList<HomeSection> copy = new ArrayList<>(source);
		if (copy.contains(null)) {
			throw new DomainValidationException("Home sections cannot contain null");
		}
		Set<UUID> ids = new HashSet<>();
		Set<HomeSectionType> types = EnumSet.noneOf(HomeSectionType.class);
		Set<Integer> positions = new HashSet<>();
		for (HomeSection section : copy) {
			if (!id.equals(section.homePageId())) {
				throw new DomainValidationException("Home section belongs to another configuration");
			}
			if (!ids.add(section.id()) || !types.add(section.type()) || !positions.add(section.position())) {
				throw new DomainValidationException("Home sections require unique ids, types and positions");
			}
		}
		if (!types.equals(EnumSet.allOf(HomeSectionType.class))) {
			throw new DomainValidationException("Home page requires every supported section type");
		}
		for (int position = 0; position < copy.size(); position++) {
			if (!positions.contains(position)) {
				throw new InvalidSectionOrderException("Home section positions must be contiguous from zero");
			}
		}
		return copy;
	}

	/** Executa a operação de domínio {@code touch} preservando as invariantes do agregado. */
	private void touch(UUID actorId, Instant now) {
		updatedAt = now;
		updatedBy = actorId;
	}

	/** Garante a pré-condição necessária para continuar a operação. */
	private void requireMutation(UUID actorId, Instant now) {
		Objects.requireNonNull(actorId, "Home page actor id is required");
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Home page update timestamp cannot move backwards");
		}
	}

	/** Retorna o valor de {@code id}. */
	public UUID id() { return id; }
	/** Retorna o instante de criação. */
	public Instant createdAt() { return createdAt; }
	/** Retorna o instante da última atualização. */
	public Instant updatedAt() { return updatedAt; }
	/** Retorna o ator responsável pela última atualização. */
	public UUID updatedBy() { return updatedBy; }
	/** Retorna o valor de {@code version}. */
	public long version() { return version; }
	/** Executa a operação de domínio {@code sections} preservando as invariantes do agregado. */
	public List<HomeSection> sections() {
		return sections.stream().sorted(Comparator.comparingInt(HomeSection::position)
				.thenComparing(HomeSection::id)).toList();
	}
}
