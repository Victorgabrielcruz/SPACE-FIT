package com.spacefit.storefrontcontent.application.model;

import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.PublicationStatus;
import com.spacefit.storefrontcontent.domain.musafit.MusaFitFeature;

import java.time.Instant;
import java.util.UUID;

/** Transporta, de forma imutável, os dados de {@code MusaFitAdminView} entre a API e a aplicação. */
public record MusaFitAdminView(UUID id, String internalName, String name, String subtitle,
		String quote, UUID desktopMediaId, UUID mobileMediaId, String imageAlt,
		boolean decorativeImage, FocalPoint focalPoint, ContentLink link, int position,
		PublicationStatus status, Instant publishedFrom, Instant publishedUntil, long version,
		Instant createdAt, Instant updatedAt, UUID createdBy, UUID updatedBy) {

	/** Converte o objeto de domínio na projeção imutável correspondente. */
	public static MusaFitAdminView from(MusaFitFeature feature) {
		return new MusaFitAdminView(feature.id(), feature.internalName(), feature.name(),
				feature.subtitle(), feature.quote(), feature.desktopMediaId(), feature.mobileMediaId(),
				feature.imageAlt(), feature.decorativeImage(), feature.focalPoint(), feature.link(),
				feature.position(), feature.status(), feature.publishedFrom(), feature.publishedUntil(),
				feature.version(), feature.createdAt(), feature.updatedAt(), feature.createdBy(),
				feature.updatedBy());
	}
}
