package com.spacefit.storefrontcontent.application;

import com.spacefit.catalog.CatalogStorefrontApi;
import com.spacefit.storefrontcontent.application.command.MusaFitDraftCommand;
import com.spacefit.storefrontcontent.application.command.PublicationCommand;
import com.spacefit.storefrontcontent.application.command.ReorderMusaFitCommand;
import com.spacefit.storefrontcontent.application.model.MusaFitAdminView;
import com.spacefit.storefrontcontent.application.port.MusaFitFeatureRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontContentIdGenerator;
import com.spacefit.storefrontcontent.application.port.StorefrontContentEventPublisher;
import com.spacefit.storefrontcontent.application.port.StorefrontMediaRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontTechnicalContext;
import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.ContentLinkType;
import com.spacefit.storefrontcontent.domain.DomainValidationException;
import com.spacefit.storefrontcontent.domain.PublicationStatus;
import com.spacefit.storefrontcontent.domain.musafit.MusaFitFeature;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Orquestra os casos de uso de {@code MusaFitApplicationService}, coordenando domínio, portas e contexto técnico. */
public class MusaFitApplicationService {

	private final MusaFitFeatureRepository features;
	private final StorefrontMediaRepository media;
	private final CatalogStorefrontApi catalog;
	private final StorefrontContentIdGenerator ids;
	private final StorefrontTechnicalContext technicalContext;
	private final StorefrontContentEventPublisher events;
	private final Clock clock;

	/** Cria o serviço e recebe explicitamente todas as dependências exigidas pelo caso de uso. */
	public MusaFitApplicationService(MusaFitFeatureRepository features, StorefrontMediaRepository media,
			CatalogStorefrontApi catalog, StorefrontContentIdGenerator ids,
			StorefrontTechnicalContext technicalContext, StorefrontContentEventPublisher events,
			Clock clock) {
		this.features = features;
		this.media = media;
		this.catalog = catalog;
		this.ids = ids;
		this.technicalContext = technicalContext;
		this.events = events;
		this.clock = clock;
	}

	/** Cria e persiste um novo rascunho após validar mídia, posição e demais referências. */
	@Transactional
	@PreAuthorize(StorefrontContentPermissions.MANAGE)
	public MusaFitAdminView createDraft(MusaFitDraftCommand command) {
		Objects.requireNonNull(command, "Musa Fit draft command is required");
		validateMedia(command.desktopMediaId(), command.mobileMediaId());
		MusaFitFeature feature = MusaFitFeature.create(ids.generate(), command.internalName(),
				command.name(), command.subtitle(), command.quote(), command.desktopMediaId(),
				command.mobileMediaId(), command.imageAlt(), command.decorativeImage(), command.focalPoint(),
				command.link(), command.position(), technicalContext.requireActorId(), clock.instant());
		List<MusaFitFeature> active = new java.util.ArrayList<>(features.findAll());
		active.add(feature);
		MusaFitFeature.validateActivePositions(active);
		return MusaFitAdminView.from(features.save(feature));
	}

	/** Atualiza um item não arquivado com controle otimista de versão e revalidação das dependências. */
	@Transactional
	@PreAuthorize(StorefrontContentPermissions.MANAGE)
	public MusaFitAdminView updateDraft(UUID featureId, long expectedVersion, MusaFitDraftCommand command) {
		Objects.requireNonNull(command, "Musa Fit draft command is required");
		MusaFitFeature feature = featureForUpdate(featureId);
		requireVersion(expectedVersion, feature.version());
		boolean published = feature.status() == PublicationStatus.PUBLISHED;
		validateMedia(command.desktopMediaId(), command.mobileMediaId());
		if (published) validateCatalogReference(command.link(), clock.instant());
		feature.update(command.internalName(), command.name(), command.subtitle(), command.quote(),
				command.desktopMediaId(), command.mobileMediaId(), command.imageAlt(),
				command.decorativeImage(), command.focalPoint(), command.link(), command.position(),
				technicalContext.requireActorId(), clock.instant());
		MusaFitFeature.validateActivePositions(features.findAll().stream()
				.map(item -> item.id().equals(feature.id()) ? feature : item).toList());
		MusaFitFeature saved = features.save(feature);
		if (published) publishHomeContentChanged();
		return MusaFitAdminView.from(saved);
	}

	/** Obtém a projeção administrativa do recurso solicitado. */
	@Transactional(readOnly = true)
	@PreAuthorize(StorefrontContentPermissions.READ)
	public MusaFitAdminView get(UUID featureId) {
		return MusaFitAdminView.from(feature(featureId));
	}

	/** Lista as projeções administrativas em ordem determinística. */
	@Transactional(readOnly = true)
	@PreAuthorize(StorefrontContentPermissions.READ)
	public List<MusaFitAdminView> list() {
		return features.findAll().stream()
				.sorted(Comparator.comparingInt(MusaFitFeature::position).thenComparing(MusaFitFeature::id))
				.map(MusaFitAdminView::from).toList();
	}

	/** Reordena atomicamente os itens ativos e registra a alteração para auditoria. */
	@Transactional
	@PreAuthorize(StorefrontContentPermissions.MANAGE)
	public List<MusaFitAdminView> reorder(ReorderMusaFitCommand command) {
		Objects.requireNonNull(command, "Musa Fit reorder command is required");
		List<MusaFitFeature> locked = features.findAllForUpdate();
		List<MusaFitFeature> active = locked.stream()
				.filter(feature -> feature.status() != PublicationStatus.ARCHIVED).toList();
		List<UUID> orderedIds = command.orderedIds();
		if (orderedIds == null || orderedIds.size() != active.size()
				|| orderedIds.stream().anyMatch(Objects::isNull)
				|| new HashSet<>(orderedIds).size() != active.size()) {
			throw new DomainValidationException("Musa Fit order must contain every non-archived feature exactly once");
		}
		Set<UUID> activeIds = active.stream().map(MusaFitFeature::id)
				.collect(java.util.stream.Collectors.toUnmodifiableSet());
		if (!activeIds.equals(new HashSet<>(orderedIds))) {
			throw new DomainValidationException("Musa Fit order contains an unknown or archived feature");
		}
		UUID actorId = technicalContext.requireActorId();
		Instant now = clock.instant();
		for (int index = 0; index < orderedIds.size(); index++) {
			UUID id = orderedIds.get(index);
			active.stream().filter(feature -> feature.id().equals(id)).findFirst().orElseThrow()
					.reorder(index, actorId, now);
		}
		List<MusaFitFeature> saved = features.reorderInTwoPhases(locked);
		technicalContext.audit("STOREFRONT_MUSA_FIT_REORDERED", "MusaFitCollection",
				"active", java.util.Map.of("itemCount", Integer.toString(active.size())));
		publishHomeContentChanged();
		return saved.stream().sorted(Comparator.comparingInt(MusaFitFeature::position))
				.map(MusaFitAdminView::from).toList();
	}

	/** Publica o conteúdo, registra auditoria e solicita a invalidação da home. */
	@Transactional
	@PreAuthorize(StorefrontContentPermissions.PUBLISH)
	public MusaFitAdminView publish(UUID featureId, PublicationCommand command) {
		Objects.requireNonNull(command, "Musa Fit publication command is required");
		MusaFitFeature feature = featureForUpdate(featureId);
		requireVersion(command.expectedVersion(), feature.version());
		validateMedia(feature.desktopMediaId(), feature.mobileMediaId());
		validateCatalogReference(feature.link(), clock.instant());
		feature.publish(command.publishedFrom(), command.publishedUntil(),
				technicalContext.requireActorId(), clock.instant());
		MusaFitFeature saved = features.save(feature);
		technicalContext.audit("STOREFRONT_MUSA_FIT_PUBLISHED", "MusaFitFeature",
				saved.id().toString(), java.util.Map.of("status", saved.status().name()));
		publishHomeContentChanged();
		return MusaFitAdminView.from(saved);
	}

	/** Arquiva o conteúdo, registra auditoria e solicita a invalidação da home. */
	@Transactional
	@PreAuthorize(StorefrontContentPermissions.PUBLISH)
	public MusaFitAdminView archive(UUID featureId, long expectedVersion) {
		MusaFitFeature feature = featureForUpdate(featureId);
		requireVersion(expectedVersion, feature.version());
		feature.archive(technicalContext.requireActorId(), clock.instant());
		MusaFitFeature saved = features.save(feature);
		technicalContext.audit("STOREFRONT_MUSA_FIT_ARCHIVED", "MusaFitFeature",
				saved.id().toString(), java.util.Map.of("status", saved.status().name()));
		publishHomeContentChanged();
		return MusaFitAdminView.from(saved);
	}

	/** Desarquiva o conteúdo como rascunho e o posiciona depois dos itens ativos. */
	@Transactional
	@PreAuthorize(StorefrontContentPermissions.PUBLISH)
	public MusaFitAdminView unarchive(UUID featureId, long expectedVersion) {
		Objects.requireNonNull(featureId, "Musa Fit id is required");
		List<MusaFitFeature> locked = features.findAllForUpdate();
		MusaFitFeature feature = locked.stream().filter(item -> item.id().equals(featureId))
				.findFirst().orElseThrow(() ->
						new StorefrontContentNotFoundException("Musa Fit feature", featureId));
		requireVersion(expectedVersion, feature.version());
		int lastActivePosition = locked.stream()
				.filter(item -> item.status() != PublicationStatus.ARCHIVED)
				.mapToInt(MusaFitFeature::position).max().orElse(-1);
		if (lastActivePosition == Integer.MAX_VALUE) {
			throw new DomainValidationException("Musa Fit position limit has been reached");
		}
		feature.unarchive(lastActivePosition + 1, technicalContext.requireActorId(), clock.instant());
		MusaFitFeature saved = features.save(feature);
		technicalContext.audit("STOREFRONT_MUSA_FIT_UNARCHIVED", "MusaFitFeature",
				saved.id().toString(), java.util.Map.of("status", saved.status().name()));
		publishHomeContentChanged();
		return MusaFitAdminView.from(saved);
	}

	/** Exclui definitivamente um rascunho ou item arquivado, preservando itens publicados. */
	@Transactional
	@PreAuthorize(StorefrontContentPermissions.MANAGE)
	public void delete(UUID featureId, long expectedVersion) {
		MusaFitFeature feature = featureForUpdate(featureId);
		requireVersion(expectedVersion, feature.version());
		feature.requireDeletable();
		String previousStatus = feature.status().name();
		features.delete(feature);
		technicalContext.audit("STOREFRONT_MUSA_FIT_DELETED", "MusaFitFeature",
				feature.id().toString(), java.util.Map.of("status", previousStatus));
		publishHomeContentChanged();
	}

	/** Valida a existência das mídias desktop e mobile referenciadas. */
	private void validateMedia(UUID desktopMediaId, UUID mobileMediaId) {
		requireMedia(desktopMediaId);
		if (mobileMediaId != null) requireMedia(mobileMediaId);
	}

	/** Exige que a mídia referenciada exista no repositório do módulo. */
	private void requireMedia(UUID mediaId) {
		Objects.requireNonNull(mediaId, "Storefront media id is required");
		if (media.findById(mediaId).isEmpty()) {
			throw new StorefrontContentNotFoundException("Storefront media", mediaId);
		}
	}

	/** Confirma no catálogo que o alvo do vínculo continua público e ativo. */
	private void validateCatalogReference(ContentLink link, Instant referenceTime) {
		if (link.type() == ContentLinkType.PRODUCT
				&& catalog.getPublicProductsByIds(List.of(link.targetId()), referenceTime).stream()
						.noneMatch(product -> link.targetId().equals(product.id()))) {
			throw new InactiveCatalogReferenceException("product", link.targetId());
		}
		if (link.type() == ContentLinkType.CATEGORY
				&& catalog.getPublicCategoriesByIds(List.of(link.targetId())).stream()
						.noneMatch(category -> link.targetId().equals(category.id()))) {
			throw new InactiveCatalogReferenceException("category", link.targetId());
		}
	}

	/** Busca o agregado solicitado ou lança uma exceção de recurso inexistente. */
	private MusaFitFeature feature(UUID featureId) {
		Objects.requireNonNull(featureId, "Musa Fit id is required");
		return features.findById(featureId)
				.orElseThrow(() -> new StorefrontContentNotFoundException("Musa Fit feature", featureId));
	}

	/** Busca o agregado com bloqueio de escrita para uma mutação transacional. */
	private MusaFitFeature featureForUpdate(UUID featureId) {
		Objects.requireNonNull(featureId, "Musa Fit id is required");
		return features.findByIdForUpdate(featureId)
				.orElseThrow(() -> new StorefrontContentNotFoundException("Musa Fit feature", featureId));
	}

	/** Compara a versão esperada com a persistida e rejeita atualização concorrente. */
	private static void requireVersion(long expected, long actual) {
		if (expected != actual) throw new ContentVersionConflictException(expected, actual);
	}

	/** Publica a sinalização interna de mudança do conteúdo da home. */
	private void publishHomeContentChanged() {
		events.homeContentChanged(technicalContext.correlationId());
	}
}
