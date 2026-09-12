package com.spacefit.storefrontcontent.api.admin;

import com.spacefit.storefrontcontent.application.model.HeroAdminView;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.PublicationStatus;

import java.time.Instant;
import java.util.UUID;

/** Representa a resposta HTTP imutável {@code HeroAdminResponse}, sem expor detalhes internos do domínio. */
public record HeroAdminResponse(UUID id, String internalName, String eyebrow, String title,
		String description, UUID desktopMediaId, UUID mobileMediaId, String imageAlt,
		boolean decorativeImage, FocalPoint focalPoint, ContentLinkResponse link,
		PublicationStatus status, Instant publishedFrom, Instant publishedUntil, int priority,
		long version, Instant createdAt, Instant updatedAt, UUID createdBy, UUID updatedBy) {

	/** Converte a projeção da aplicação no contrato público correspondente. */
	public static HeroAdminResponse from(HeroAdminView view) {
		return new HeroAdminResponse(view.id(), view.internalName(), view.eyebrow(), view.title(),
				view.description(), view.desktopMediaId(), view.mobileMediaId(), view.imageAlt(),
				view.decorativeImage(), view.focalPoint(), ContentLinkResponse.from(view.link()),
				view.status(), view.publishedFrom(), view.publishedUntil(), view.priority(),
				view.version(), view.createdAt(), view.updatedAt(), view.createdBy(), view.updatedBy());
	}
}
