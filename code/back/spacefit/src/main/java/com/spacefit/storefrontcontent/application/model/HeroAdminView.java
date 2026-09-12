package com.spacefit.storefrontcontent.application.model;

import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.PublicationStatus;
import com.spacefit.storefrontcontent.domain.hero.HeroBanner;

import java.time.Instant;
import java.util.UUID;

/** Transporta, de forma imutável, os dados de {@code HeroAdminView} entre a API e a aplicação. */
public record HeroAdminView(UUID id, String internalName, String eyebrow, String title,
		String description, UUID desktopMediaId, UUID mobileMediaId, String imageAlt,
		boolean decorativeImage, FocalPoint focalPoint, ContentLink link, PublicationStatus status,
		Instant publishedFrom, Instant publishedUntil, int priority, long version,
		Instant createdAt, Instant updatedAt, UUID createdBy, UUID updatedBy) {

	/** Converte o objeto de domínio na projeção imutável correspondente. */
	public static HeroAdminView from(HeroBanner hero) {
		return new HeroAdminView(hero.id(), hero.internalName(), hero.eyebrow(), hero.title(),
				hero.description(), hero.desktopMediaId(), hero.mobileMediaId(), hero.imageAlt(),
				hero.decorativeImage(), hero.focalPoint(), hero.link(), hero.status(),
				hero.publishedFrom(), hero.publishedUntil(), hero.priority(), hero.version(),
				hero.createdAt(), hero.updatedAt(), hero.createdBy(), hero.updatedBy());
	}
}
