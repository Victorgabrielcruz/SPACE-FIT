package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.categoryspotlight.FeaturedCategorySlot;
import com.spacefit.storefrontcontent.domain.hero.HeroBanner;
import com.spacefit.storefrontcontent.domain.home.HomePageConfiguration;
import com.spacefit.storefrontcontent.domain.home.HomeSection;
import com.spacefit.storefrontcontent.domain.media.StorefrontMedia;
import com.spacefit.storefrontcontent.domain.musafit.MusaFitFeature;

import java.util.Collection;
import java.util.List;

/** Converte entidades JPA e agregados de domínio sem permitir vazamento entre as camadas. */
final class StorefrontContentPersistenceMapper {

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	private StorefrontContentPersistenceMapper() {}

	/** Executa a operação técnica {@code home} conforme o contrato do adapter. */
	static HomePageConfiguration home(HomePageConfigurationEntity entity,
			Collection<HomeSectionEntity> sectionEntities) {
		List<HomeSection> sections = sectionEntities.stream().map(section -> HomeSection.restore(
				section.id(), section.homePageId(), section.type(), section.title(), section.enabled(),
				section.position())).toList();
		return HomePageConfiguration.restore(entity.id(), entity.createdAt(), entity.updatedAt(),
				entity.updatedBy(), entity.version(), sections);
	}

	/** Executa a operação técnica {@code hero} conforme o contrato do adapter. */
	static HeroBanner hero(HeroBannerEntity entity) {
		return HeroBanner.restore(entity.id(), entity.internalName(), entity.eyebrow(), entity.title(),
				entity.description(), entity.desktopMediaId(), entity.mobileMediaId(), entity.imageAlt(),
				entity.decorativeImage(), new FocalPoint(entity.focalX(), entity.focalY()),
				link(entity.linkType(), entity.linkTargetId(), entity.internalPath(), entity.ctaLabel()),
				entity.status(), entity.publishedFrom(), entity.publishedUntil(), entity.priority(),
				entity.version(), entity.createdAt(), entity.updatedAt(), entity.createdBy(), entity.updatedBy());
	}

	/** Executa a operação técnica {@code musa} conforme o contrato do adapter. */
	static MusaFitFeature musa(MusaFitFeatureEntity entity) {
		return MusaFitFeature.restore(entity.id(), entity.internalName(), entity.name(), entity.subtitle(),
				entity.quote(), entity.desktopMediaId(), entity.mobileMediaId(), entity.imageAlt(),
				entity.decorativeImage(), new FocalPoint(entity.focalX(), entity.focalY()),
				link(entity.linkType(), entity.linkTargetId(), entity.internalPath(), entity.ctaLabel()),
				entity.position(), entity.status(), entity.publishedFrom(), entity.publishedUntil(),
				entity.version(), entity.createdAt(), entity.updatedAt(), entity.createdBy(), entity.updatedBy());
	}

	/** Executa a operação técnica {@code media} conforme o contrato do adapter. */
	static StorefrontMedia media(StorefrontMediaEntity entity) {
		return StorefrontMedia.restore(entity.id(), entity.storageId(), entity.originalFileName(),
				entity.contentType(), entity.sizeBytes(), entity.width(), entity.height(), entity.sha256(),
				entity.createdAt(), entity.createdBy());
	}

	/** Executa a operação técnica {@code featured} conforme o contrato do adapter. */
	static FeaturedCategorySlot featured(FeaturedCategorySlotEntity entity) {
		return FeaturedCategorySlot.restore(entity.id(), entity.homePageId(), entity.categoryId(),
				entity.position(), entity.createdAt(), entity.updatedAt());
	}

	/** Executa a operação técnica {@code link} conforme o contrato do adapter. */
	private static ContentLink link(com.spacefit.storefrontcontent.domain.ContentLinkType type,
			java.util.UUID targetId, String internalPath, String ctaLabel) {
		return new ContentLink(type, targetId, internalPath, ctaLabel);
	}
}
