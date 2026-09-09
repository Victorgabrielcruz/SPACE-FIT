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
import com.spacefit.storefrontcontent.domain.ContentPublicationStateException;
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

public class MusaFitApplicationService {

	private final MusaFitFeatureRepository features;
	private final StorefrontMediaRepository media;
	private final CatalogStorefrontApi catalog;
	private final StorefrontContentIdGenerator ids;
	private final StorefrontTechnicalContext technicalContext;
	private final StorefrontContentEventPublisher events;
	private final Clock clock;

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

	@Transactional
	@PreAuthorize(StorefrontContentPermissions.MANAGE)
	public MusaFitAdminView updateDraft(UUID featureId, long expectedVersion, MusaFitDraftCommand command) {
		Objects.requireNonNull(command, "Musa Fit draft command is required");
		MusaFitFeature feature = featureForUpdate(featureId);
		requireVersion(expectedVersion, feature.version());
		if (feature.status() != PublicationStatus.DRAFT) {
			throw new ContentPublicationStateException("Only a draft Musa Fit feature can be edited");
		}
		validateMedia(command.desktopMediaId(), command.mobileMediaId());
		feature.update(command.internalName(), command.name(), command.subtitle(), command.quote(),
				command.desktopMediaId(), command.mobileMediaId(), command.imageAlt(),
				command.decorativeImage(), command.focalPoint(), command.link(), command.position(),
				technicalContext.requireActorId(), clock.instant());
		MusaFitFeature.validateActivePositions(features.findAll().stream()
				.map(item -> item.id().equals(feature.id()) ? feature : item).toList());
		return MusaFitAdminView.from(features.save(feature));
	}

	@Transactional(readOnly = true)
	@PreAuthorize(StorefrontContentPermissions.READ)
	public MusaFitAdminView get(UUID featureId) {
		return MusaFitAdminView.from(feature(featureId));
	}

	@Transactional(readOnly = true)
	@PreAuthorize(StorefrontContentPermissions.READ)
	public List<MusaFitAdminView> list() {
		return features.findAll().stream()
				.sorted(Comparator.comparingInt(MusaFitFeature::position).thenComparing(MusaFitFeature::id))
				.map(MusaFitAdminView::from).toList();
	}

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

	private void validateMedia(UUID desktopMediaId, UUID mobileMediaId) {
		requireMedia(desktopMediaId);
		if (mobileMediaId != null) requireMedia(mobileMediaId);
	}

	private void requireMedia(UUID mediaId) {
		Objects.requireNonNull(mediaId, "Storefront media id is required");
		if (media.findById(mediaId).isEmpty()) {
			throw new StorefrontContentNotFoundException("Storefront media", mediaId);
		}
	}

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

	private MusaFitFeature feature(UUID featureId) {
		Objects.requireNonNull(featureId, "Musa Fit id is required");
		return features.findById(featureId)
				.orElseThrow(() -> new StorefrontContentNotFoundException("Musa Fit feature", featureId));
	}

	private MusaFitFeature featureForUpdate(UUID featureId) {
		Objects.requireNonNull(featureId, "Musa Fit id is required");
		return features.findByIdForUpdate(featureId)
				.orElseThrow(() -> new StorefrontContentNotFoundException("Musa Fit feature", featureId));
	}

	private static void requireVersion(long expected, long actual) {
		if (expected != actual) throw new ContentVersionConflictException(expected, actual);
	}

	private void publishHomeContentChanged() {
		events.homeContentChanged(technicalContext.correlationId());
	}
}
