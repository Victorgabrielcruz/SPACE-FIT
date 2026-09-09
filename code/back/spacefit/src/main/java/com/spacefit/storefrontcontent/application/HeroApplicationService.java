package com.spacefit.storefrontcontent.application;

import com.spacefit.catalog.CatalogStorefrontApi;
import com.spacefit.storefrontcontent.application.command.HeroDraftCommand;
import com.spacefit.storefrontcontent.application.command.PublicationCommand;
import com.spacefit.storefrontcontent.application.model.HeroAdminView;
import com.spacefit.storefrontcontent.application.port.HeroBannerRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontContentIdGenerator;
import com.spacefit.storefrontcontent.application.port.StorefrontContentEventPublisher;
import com.spacefit.storefrontcontent.application.port.StorefrontMediaRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontTechnicalContext;
import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.ContentLinkType;
import com.spacefit.storefrontcontent.domain.ContentPublicationStateException;
import com.spacefit.storefrontcontent.domain.hero.HeroBanner;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class HeroApplicationService {

	private final HeroBannerRepository heroes;
	private final StorefrontMediaRepository media;
	private final CatalogStorefrontApi catalog;
	private final StorefrontContentIdGenerator ids;
	private final StorefrontTechnicalContext technicalContext;
	private final StorefrontContentEventPublisher events;
	private final Clock clock;

	public HeroApplicationService(HeroBannerRepository heroes, StorefrontMediaRepository media,
			CatalogStorefrontApi catalog, StorefrontContentIdGenerator ids,
			StorefrontTechnicalContext technicalContext, StorefrontContentEventPublisher events,
			Clock clock) {
		this.heroes = heroes;
		this.media = media;
		this.catalog = catalog;
		this.ids = ids;
		this.technicalContext = technicalContext;
		this.events = events;
		this.clock = clock;
	}

	@Transactional
	@PreAuthorize(StorefrontContentPermissions.MANAGE)
	public HeroAdminView createDraft(HeroDraftCommand command) {
		Objects.requireNonNull(command, "Hero draft command is required");
		validateMedia(command.desktopMediaId(), command.mobileMediaId());
		UUID actorId = technicalContext.requireActorId();
		HeroBanner hero = HeroBanner.create(ids.generate(), command.internalName(), command.eyebrow(),
				command.title(), command.description(), command.desktopMediaId(), command.mobileMediaId(),
				command.imageAlt(), command.decorativeImage(), command.focalPoint(), command.link(),
				command.priority(), actorId, clock.instant());
		return HeroAdminView.from(heroes.save(hero));
	}

	@Transactional
	@PreAuthorize(StorefrontContentPermissions.MANAGE)
	public HeroAdminView updateDraft(UUID heroId, long expectedVersion, HeroDraftCommand command) {
		Objects.requireNonNull(command, "Hero draft command is required");
		HeroBanner hero = heroForUpdate(heroId);
		requireVersion(expectedVersion, hero.version());
		if (hero.status() != com.spacefit.storefrontcontent.domain.PublicationStatus.DRAFT) {
			throw new ContentPublicationStateException("Only a draft Hero can be edited");
		}
		validateMedia(command.desktopMediaId(), command.mobileMediaId());
		hero.update(command.internalName(), command.eyebrow(), command.title(), command.description(),
				command.desktopMediaId(), command.mobileMediaId(), command.imageAlt(),
				command.decorativeImage(), command.focalPoint(), command.link(), command.priority(),
				technicalContext.requireActorId(), clock.instant());
		return HeroAdminView.from(heroes.save(hero));
	}

	@Transactional(readOnly = true)
	@PreAuthorize(StorefrontContentPermissions.READ)
	public HeroAdminView get(UUID heroId) {
		return HeroAdminView.from(hero(heroId));
	}

	@Transactional(readOnly = true)
	@PreAuthorize(StorefrontContentPermissions.READ)
	public List<HeroAdminView> list() {
		return heroes.findAll().stream()
				.sorted(Comparator.comparing(HeroBanner::updatedAt).reversed().thenComparing(HeroBanner::id))
				.map(HeroAdminView::from).toList();
	}

	@Transactional
	@PreAuthorize(StorefrontContentPermissions.PUBLISH)
	public HeroAdminView publish(UUID heroId, PublicationCommand command) {
		Objects.requireNonNull(command, "Hero publication command is required");
		HeroBanner hero = heroForUpdate(heroId);
		requireVersion(command.expectedVersion(), hero.version());
		validateMedia(hero.desktopMediaId(), hero.mobileMediaId());
		validateCatalogReference(hero.link(), clock.instant());
		hero.publish(command.publishedFrom(), command.publishedUntil(),
				technicalContext.requireActorId(), clock.instant());
		HeroBanner saved = heroes.save(hero);
		technicalContext.audit("STOREFRONT_HERO_PUBLISHED", "HeroBanner",
				saved.id().toString(), java.util.Map.of("status", saved.status().name()));
		publishHomeContentChanged();
		return HeroAdminView.from(saved);
	}

	@Transactional
	@PreAuthorize(StorefrontContentPermissions.PUBLISH)
	public HeroAdminView archive(UUID heroId, long expectedVersion) {
		HeroBanner hero = heroForUpdate(heroId);
		requireVersion(expectedVersion, hero.version());
		hero.archive(technicalContext.requireActorId(), clock.instant());
		HeroBanner saved = heroes.save(hero);
		technicalContext.audit("STOREFRONT_HERO_ARCHIVED", "HeroBanner",
				saved.id().toString(), java.util.Map.of("status", saved.status().name()));
		publishHomeContentChanged();
		return HeroAdminView.from(saved);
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

	private HeroBanner hero(UUID heroId) {
		Objects.requireNonNull(heroId, "Hero id is required");
		return heroes.findById(heroId)
				.orElseThrow(() -> new StorefrontContentNotFoundException("Hero", heroId));
	}

	private HeroBanner heroForUpdate(UUID heroId) {
		Objects.requireNonNull(heroId, "Hero id is required");
		return heroes.findByIdForUpdate(heroId)
				.orElseThrow(() -> new StorefrontContentNotFoundException("Hero", heroId));
	}

	private static void requireVersion(long expected, long actual) {
		if (expected != actual) throw new ContentVersionConflictException(expected, actual);
	}

	private void publishHomeContentChanged() {
		events.homeContentChanged(technicalContext.correlationId());
	}
}
