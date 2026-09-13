package com.spacefit.storefrontcontent.application;

import com.spacefit.catalog.CatalogStorefrontApi;
import com.spacefit.catalog.NewArrivalsSelectionWindow;
import com.spacefit.catalog.NewArrivalsView;
import com.spacefit.catalog.StorefrontCategoryView;
import com.spacefit.catalog.StorefrontProductView;
import com.spacefit.storefrontcontent.application.command.HomeSectionUpdate;
import com.spacefit.storefrontcontent.application.command.SetFeaturedCategoriesCommand;
import com.spacefit.storefrontcontent.application.command.UpdateHomeSectionsCommand;
import com.spacefit.storefrontcontent.application.model.HomeConfigurationAdminView;
import com.spacefit.storefrontcontent.application.model.StorefrontHomeView;
import com.spacefit.storefrontcontent.application.port.FeaturedCategorySlotRepository;
import com.spacefit.storefrontcontent.application.port.HeroBannerRepository;
import com.spacefit.storefrontcontent.application.port.HomePageConfigurationRepository;
import com.spacefit.storefrontcontent.application.port.MusaFitFeatureRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontContentIdGenerator;
import com.spacefit.storefrontcontent.application.port.StorefrontContentEventPublisher;
import com.spacefit.storefrontcontent.application.port.StorefrontContentObservability;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import com.spacefit.storefrontcontent.application.port.StorefrontTechnicalContext;
import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.ContentLinkType;
import com.spacefit.storefrontcontent.domain.DomainValidationException;
import com.spacefit.storefrontcontent.domain.PublicationStatus;
import com.spacefit.storefrontcontent.domain.categoryspotlight.DuplicateFeaturedCategoryException;
import com.spacefit.storefrontcontent.domain.categoryspotlight.FeaturedCategorySlot;
import com.spacefit.storefrontcontent.domain.hero.HeroBanner;
import com.spacefit.storefrontcontent.domain.hero.HeroBannerSelector;
import com.spacefit.storefrontcontent.domain.home.HomePageConfiguration;
import com.spacefit.storefrontcontent.domain.home.HomeSection;
import com.spacefit.storefrontcontent.domain.home.HomeSectionType;
import com.spacefit.storefrontcontent.domain.musafit.MusaFitFeature;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.Clock;
import java.time.Instant;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Orquestra os casos de uso de {@code StorefrontHomeApplicationService}, coordenando domínio, portas e contexto técnico. */
public class StorefrontHomeApplicationService {

	public static final int DEFAULT_NEW_ARRIVALS_LIMIT = 8;
	public static final int DEFAULT_MUSA_FIT_LIMIT = 12;

	private final HomePageConfigurationRepository homes;
	private final HeroBannerRepository heroes;
	private final MusaFitFeatureRepository musaFit;
	private final FeaturedCategorySlotRepository featuredCategories;
	private final CatalogStorefrontApi catalog;
	private final StorefrontContentIdGenerator ids;
	private final StorefrontTechnicalContext technicalContext;
	private final StorefrontHomeCache cache;
	private final StorefrontContentEventPublisher events;
	private final Clock clock;
	private final StorefrontContentObservability observability;

	/** Cria o serviço e recebe explicitamente todas as dependências exigidas pelo caso de uso. */
	public StorefrontHomeApplicationService(HomePageConfigurationRepository homes,
			HeroBannerRepository heroes, MusaFitFeatureRepository musaFit,
			FeaturedCategorySlotRepository featuredCategories, CatalogStorefrontApi catalog,
			StorefrontContentIdGenerator ids, StorefrontTechnicalContext technicalContext,
			StorefrontHomeCache cache, StorefrontContentEventPublisher events, Clock clock) {
		this.homes = homes;
		this.heroes = heroes;
		this.musaFit = musaFit;
		this.featuredCategories = featuredCategories;
		this.catalog = catalog;
		this.ids = ids;
		this.technicalContext = technicalContext;
		this.cache = cache;
		this.events = events;
		this.clock = clock;
		this.observability = StorefrontContentObservability.NO_OP;
	}

	/** Cria o serviço e recebe explicitamente todas as dependências exigidas pelo caso de uso. */
	public StorefrontHomeApplicationService(HomePageConfigurationRepository homes,
			HeroBannerRepository heroes, MusaFitFeatureRepository musaFit,
			FeaturedCategorySlotRepository featuredCategories, CatalogStorefrontApi catalog,
			StorefrontContentIdGenerator ids, StorefrontTechnicalContext technicalContext,
			StorefrontHomeCache cache, StorefrontContentEventPublisher events, Clock clock,
			StorefrontContentObservability observability) {
		this.homes = homes;
		this.heroes = heroes;
		this.musaFit = musaFit;
		this.featuredCategories = featuredCategories;
		this.catalog = catalog;
		this.ids = ids;
		this.technicalContext = technicalContext;
		this.cache = cache;
		this.events = events;
		this.clock = clock;
		this.observability = Objects.requireNonNull(observability);
	}

	/** Compõe e retorna a página inicial pública, aproveitando o cache quando disponível. */
	@Transactional(readOnly = true)
	public StorefrontHomeView getPublicStorefrontHome() {
		return getPublicStorefrontHomeResource().home();
	}

	/** Compõe uma pré-visualização administrativa no instante informado, incluindo avisos editoriais. */
	@Transactional(readOnly = true)
	public StorefrontHomeCache.Entry getPublicStorefrontHomeResource() {
		java.util.Optional<StorefrontHomeCache.Entry> cached = cache.get();
		if (cached != null && cached.isPresent()) return cached.get();
		StorefrontHomeView home = measuredCompose(clock.instant(), false);
		StorefrontHomeCache.Entry stored = cache.put(home);
		return stored == null ? new StorefrontHomeCache.Entry(null, home) : stored;
	}

	/**
	 * Compõe uma pré-visualização administrativa no instante informado.
	 *
	 * @param referenceTime instante em que as janelas de publicação serão avaliadas
	 * @return representação da home para pré-visualização, incluindo avisos editoriais
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(StorefrontContentPermissions.READ)
	public StorefrontHomeView getStorefrontHomePreview(Instant referenceTime) {
		return measuredCompose(Objects.requireNonNull(referenceTime, "Preview reference time is required"), true);
	}

	/** Mede a duração e delega a composição da home, distinguindo leitura pública de preview. */
	private StorefrontHomeView measuredCompose(Instant referenceTime, boolean preview) {
		long started = System.nanoTime();
		try {
			return compose(referenceTime, preview);
		} finally {
			observability.composition(Duration.ofNanos(System.nanoTime() - started), preview);
		}
	}

	/** Retorna a configuração administrativa atual da página inicial. */
	@Transactional(readOnly = true)
	@PreAuthorize(StorefrontContentPermissions.READ)
	public HomeConfigurationAdminView getHomeConfiguration() {
		HomePageConfiguration home = home();
		return HomeConfigurationAdminView.from(home, featuredCategories.findByHomePageId(home.id()));
	}

	/** Atualiza conteúdo, visibilidade e ordem das seções com controle de versão. */
	@Transactional
	@PreAuthorize(StorefrontContentPermissions.MANAGE)
	public HomeConfigurationAdminView updateHomeSections(UpdateHomeSectionsCommand command) {
		Objects.requireNonNull(command, "Home sections command is required");
		HomePageConfiguration home = homeForUpdate();
		requireVersion(command.expectedVersion(), home.version());
		List<HomeSectionUpdate> updates = command.sections();
		if (updates == null || updates.size() != home.sections().size()
				|| updates.stream().anyMatch(Objects::isNull)) {
			throw new DomainValidationException("Home update must contain every section exactly once");
		}
		Set<UUID> updateIds = new HashSet<>();
		for (HomeSectionUpdate update : updates) {
			if (update.sectionId() == null || !updateIds.add(update.sectionId())) {
				throw new DomainValidationException("Home update contains a missing or duplicate section id");
			}
		}
		Set<UUID> currentIds = home.sections().stream().map(HomeSection::id)
				.collect(java.util.stream.Collectors.toUnmodifiableSet());
		if (!currentIds.equals(updateIds)) {
			throw new DomainValidationException("Home update contains an unknown section");
		}
		UUID actorId = technicalContext.requireActorId();
		Instant now = clock.instant();
		for (HomeSectionUpdate update : updates) {
			home.updateSection(update.sectionId(), update.title(), update.enabled(), actorId, now);
		}
		home.reorderSections(command.orderedSectionIds(), actorId, now);
		HomePageConfiguration saved = homes.save(home);
		technicalContext.audit("STOREFRONT_HOME_UPDATED", "HomePageConfiguration",
				saved.id().toString(), Map.of("sectionCount", Integer.toString(updates.size())));
		publishHomeContentChanged();
		return HomeConfigurationAdminView.from(saved, featuredCategories.findByHomePageId(saved.id()));
	}

	/** Substitui atomicamente a seleção ordenada de categorias em destaque. */
	@Transactional
	@PreAuthorize(StorefrontContentPermissions.MANAGE)
	public HomeConfigurationAdminView setFeaturedCategories(SetFeaturedCategoriesCommand command) {
		Objects.requireNonNull(command, "Featured categories command is required");
		HomePageConfiguration home = homeForUpdate();
		requireVersion(command.expectedHomeVersion(), home.version());
		List<UUID> categoryIds = command.categoryIds();
		if (categoryIds == null || categoryIds.stream().anyMatch(Objects::isNull)) {
			throw new DomainValidationException("Featured category ids are required");
		}
		if (new HashSet<>(categoryIds).size() != categoryIds.size()) {
			throw new DuplicateFeaturedCategoryException();
		}
		Set<UUID> publicCategoryIds = catalog.getPublicCategories().stream()
				.map(StorefrontCategoryView::id).collect(java.util.stream.Collectors.toSet());
		if (categoryIds.size() != publicCategoryIds.size()
				|| !publicCategoryIds.equals(new HashSet<>(categoryIds))) {
			throw new DomainValidationException("Category order must contain every public category exactly once");
		}
		List<FeaturedCategorySlot> existing = featuredCategories.findByHomePageIdForUpdate(home.id());
		Map<UUID, FeaturedCategorySlot> existingByCategory = existing.stream()
				.collect(java.util.stream.Collectors.toMap(FeaturedCategorySlot::categoryId, slot -> slot));
		Instant now = clock.instant();
		List<FeaturedCategorySlot> replacement = new ArrayList<>();
		for (int position = 0; position < categoryIds.size(); position++) {
			UUID categoryId = categoryIds.get(position);
			FeaturedCategorySlot previous = existingByCategory.get(categoryId);
			replacement.add(previous == null
					? FeaturedCategorySlot.create(ids.generate(), home.id(), categoryId, position, now)
					: FeaturedCategorySlot.restore(previous.id(), home.id(), categoryId, position,
							previous.createdAt(), now));
		}
		FeaturedCategorySlot.validateSelection(home.id(), replacement);
		List<FeaturedCategorySlot> savedSlots = featuredCategories.replace(home.id(), replacement);
		home.markChanged(technicalContext.requireActorId(), now);
		HomePageConfiguration savedHome = homes.save(home);
		technicalContext.audit("STOREFRONT_FEATURED_CATEGORIES_UPDATED",
				"HomePageConfiguration", savedHome.id().toString(),
				Map.of("categoryCount", Integer.toString(categoryIds.size())));
		publishHomeContentChanged();
		return HomeConfigurationAdminView.from(savedHome, savedSlots);
	}

	/** Carrega conteúdo editorial e dados do catálogo em lote e monta as seções visíveis na ordem configurada. */
	private StorefrontHomeView compose(Instant referenceTime, boolean preview) {
		HomePageConfiguration home = home();
		List<HomeSection> enabledSections = home.sections().stream().filter(HomeSection::enabled).toList();
		List<HeroBanner> allHeroes = preview ? heroes.findPreviewCandidates()
				: heroes.findEffectiveAt(referenceTime);
		HeroBanner selectedHero = (preview ? HeroBannerSelector.selectPreview(allHeroes)
				: HeroBannerSelector.select(allHeroes, referenceTime)).orElse(null);
		List<MusaFitFeature> selectedMusaFit = preview
				? musaFit.findPreviewCandidates(DEFAULT_MUSA_FIT_LIMIT)
				: musaFit.findEffectiveAt(referenceTime, DEFAULT_MUSA_FIT_LIMIT);
		List<FeaturedCategorySlot> slots = featuredCategories.findByHomePageId(home.id()).stream()
				.sorted(Comparator.comparingInt(FeaturedCategorySlot::position)
						.thenComparing(FeaturedCategorySlot::id)).toList();

		CatalogData catalogData = loadCatalogData(selectedHero, selectedMusaFit, slots, referenceTime,
				enabledSections.stream().anyMatch(section -> section.type() == HomeSectionType.NEW_ARRIVALS));
		List<StorefrontHomeView.PreviewWarning> warnings = preview
				? previewWarnings(allHeroes, referenceTime, catalogData.missingReferences) : List.of();
		List<StorefrontHomeView.Section> sections = enabledSections.stream()
				.map(section -> section(section, selectedHero, selectedMusaFit, slots, catalogData))
				.toList();
		return new StorefrontHomeView(referenceTime, preview, sections, warnings);
	}

	/** Resolve em lote todas as referências externas necessárias para a composição. */
	private CatalogData loadCatalogData(HeroBanner hero, List<MusaFitFeature> features,
			List<FeaturedCategorySlot> slots, Instant referenceTime, boolean includeNewArrivals) {
		Set<UUID> productIds = new LinkedHashSet<>();
		Set<UUID> categoryIds = slots.stream().map(FeaturedCategorySlot::categoryId)
				.collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
		List<ContentLink> links = new ArrayList<>();
		if (hero != null) links.add(hero.link());
		links.addAll(features.stream().map(MusaFitFeature::link).toList());
		for (ContentLink link : links) {
			if (link.type() == ContentLinkType.PRODUCT) productIds.add(link.targetId());
			if (link.type() == ContentLinkType.CATEGORY) categoryIds.add(link.targetId());
		}

		Map<UUID, StorefrontProductView> products = new HashMap<>();
		Map<UUID, StorefrontCategoryView> categories = new HashMap<>();
		NewArrivalsView newArrivals = emptyNewArrivals();
		Set<UUID> missing = new HashSet<>();
		if (!productIds.isEmpty()) {
			try {
				catalog.getPublicProductsByIds(productIds, referenceTime)
						.forEach(product -> products.put(product.id(), product));
			} catch (RuntimeException unavailable) {
				products.clear();
			}
		}
		try {
			catalog.getPublicCategories().forEach(category -> categories.put(category.id(), category));
		} catch (RuntimeException unavailable) {
			categories.clear();
		}
		if (includeNewArrivals) {
			try {
				newArrivals = catalog.getNewArrivals(DEFAULT_NEW_ARRIVALS_LIMIT, referenceTime);
			} catch (RuntimeException unavailable) {
				newArrivals = emptyNewArrivals();
			}
		}
		productIds.stream().filter(id -> !products.containsKey(id)).forEach(missing::add);
		categoryIds.stream().filter(id -> !categories.containsKey(id)).forEach(missing::add);
		missing.forEach(ignored -> observability.invalidCatalogReference());
		return new CatalogData(products, categories, newArrivals, missing);
	}

	/** Monta o payload correspondente ao tipo da seção configurada. */
	private StorefrontHomeView.Section section(HomeSection section, HeroBanner hero,
			List<MusaFitFeature> features, List<FeaturedCategorySlot> slots, CatalogData catalogData) {
		StorefrontHomeView.Payload payload = switch (section.type()) {
			case HERO -> new StorefrontHomeView.HeroPayload(hero == null ? null : hero(hero, catalogData));
			case FEATURED_CATEGORIES -> new StorefrontHomeView.FeaturedCategoriesPayload(
					orderedCategories(slots, catalogData.categories));
			case NEW_ARRIVALS -> new StorefrontHomeView.NewArrivalsPayload(catalogData.newArrivals);
			case MUSA_FIT -> new StorefrontHomeView.MusaFitPayload(features.stream()
					.map(feature -> musa(feature, catalogData)).toList());
		};
		String title = section.type() == HomeSectionType.NEW_ARRIVALS
				? catalogData.newArrivals.title() : section.title();
		return new StorefrontHomeView.Section(section.type(), title, section.position(), payload);
	}

	/** Executa a operação de aplicação {@code orderedCategories} conforme o contrato desta classe. */
	private static List<StorefrontCategoryView> orderedCategories(List<FeaturedCategorySlot> slots,
			Map<UUID, StorefrontCategoryView> categories) {
		Map<UUID, Integer> configuredPositions = slots.stream()
				.collect(java.util.stream.Collectors.toMap(FeaturedCategorySlot::categoryId,
						FeaturedCategorySlot::position));
		return categories.values().stream().sorted(
				Comparator.comparingInt((StorefrontCategoryView category) ->
						configuredPositions.getOrDefault(category.id(), Integer.MAX_VALUE))
						.thenComparingInt(category -> category.parentId() == null ? 0 : 1)
						.thenComparingInt(StorefrontCategoryView::position)
						.thenComparing(StorefrontCategoryView::name)
						.thenComparing(StorefrontCategoryView::id)).toList();
	}

	/** Converte o Hero selecionado em projeção pública e resolve seu CTA. */
	private static StorefrontHomeView.Hero hero(HeroBanner hero, CatalogData data) {
		return new StorefrontHomeView.Hero(hero.eyebrow(), hero.title(), hero.description(),
				hero.desktopMediaId(), hero.effectiveMobileMediaId(), hero.imageAlt(), hero.decorativeImage(),
				hero.focalPoint(), resolve(hero.link(), data));
	}

	/** Converte um destaque Musa Fit em projeção pública e resolve seu CTA. */
	private static StorefrontHomeView.Musa musa(MusaFitFeature feature, CatalogData data) {
		return new StorefrontHomeView.Musa(feature.name(), feature.subtitle(), feature.quote(),
				feature.desktopMediaId(), feature.effectiveMobileMediaId(), feature.imageAlt(),
				feature.decorativeImage(), feature.focalPoint(), resolve(feature.link(), data));
	}

	/** Resolve o CTA apenas quando seu alvo continua disponível publicamente. */
	private static StorefrontHomeView.ResolvedLink resolve(ContentLink link, CatalogData data) {
		return switch (link.type()) {
			case NONE -> null;
			case INTERNAL_PATH -> new StorefrontHomeView.ResolvedLink(link.ctaLabel(), link.internalPath());
			case PRODUCT -> data.products.containsKey(link.targetId())
					? new StorefrontHomeView.ResolvedLink(link.ctaLabel(), "/products/" + link.targetId()) : null;
			case CATEGORY -> data.categories.containsKey(link.targetId())
					? new StorefrontHomeView.ResolvedLink(link.ctaLabel(),
							data.categories.get(link.targetId()).publicPath()) : null;
		};
	}

	/** Produz avisos não bloqueantes para conflitos visíveis na pré-visualização. */
	private static List<StorefrontHomeView.PreviewWarning> previewWarnings(List<HeroBanner> heroes,
			Instant referenceTime, Set<UUID> missingReferences) {
		List<StorefrontHomeView.PreviewWarning> warnings = new ArrayList<>();
		List<HeroBanner> effective = heroes.stream()
				.filter(hero -> hero.effectivelyPublishedAt(referenceTime)).toList();
		if (effective.size() > 1) {
			warnings.add(new StorefrontHomeView.PreviewWarning("OVERLAPPING_HERO",
					"More than one Hero is effectively published at the preview time", null));
		}
		missingReferences.stream().sorted().forEach(id -> warnings.add(
				new StorefrontHomeView.PreviewWarning("INACTIVE_CATALOG_REFERENCE",
						"Catalog reference is inactive or unavailable", id)));
		return List.copyOf(warnings);
	}

	/** Cria a representação vazia usada quando a seção de lançamentos não precisa ser consultada. */
	private static NewArrivalsView emptyNewArrivals() {
		return new NewArrivalsView(NewArrivalsSelectionWindow.LATEST.title(),
				NewArrivalsSelectionWindow.LATEST, List.of());
	}

	/** Busca o agregado solicitado ou lança uma exceção de recurso inexistente. */
	private HomePageConfiguration home() {
		return homes.findCurrent()
				.orElseThrow(() -> new StorefrontContentNotFoundException("Home page configuration"));
	}

	/** Busca o agregado com bloqueio de escrita para uma mutação transacional. */
	private HomePageConfiguration homeForUpdate() {
		return homes.findCurrentForUpdate()
				.orElseThrow(() -> new StorefrontContentNotFoundException("Home page configuration"));
	}

	/** Compara a versão esperada com a persistida e rejeita atualização concorrente. */
	private static void requireVersion(long expected, long actual) {
		if (expected != actual) throw new ContentVersionConflictException(expected, actual);
	}

	/** Publica a sinalização interna de mudança do conteúdo da home. */
	private void publishHomeContentChanged() {
		events.homeContentChanged(technicalContext.correlationId());
	}

	/** Transporta, de forma imutável, os dados de {@code CatalogData} entre a API e a aplicação. */
	private record CatalogData(Map<UUID, StorefrontProductView> products,
			Map<UUID, StorefrontCategoryView> categories, NewArrivalsView newArrivals,
			Set<UUID> missingReferences) {}
}
