package com.spacefit.storefrontcontent.api.admin;

import com.spacefit.storefrontcontent.application.model.MusaFitAdminView;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.PublicationStatus;

import java.time.Instant;
import java.util.UUID;

/** Representa a resposta HTTP imutável {@code MusaFitAdminResponse}, sem expor detalhes internos do domínio. */
public record MusaFitAdminResponse(UUID id, String internalName, String name, String subtitle,
		String quote, UUID desktopMediaId, UUID mobileMediaId, String imageAlt,
		boolean decorativeImage, FocalPoint focalPoint, ContentLinkResponse link, int position,
		PublicationStatus status, Instant publishedFrom, Instant publishedUntil, long version,
		Instant createdAt, Instant updatedAt, UUID createdBy, UUID updatedBy) {

	/** Converte a projeção da aplicação no contrato público correspondente. */
	public static MusaFitAdminResponse from(MusaFitAdminView view) {
		return new MusaFitAdminResponse(view.id(), view.internalName(), view.name(), view.subtitle(),
				view.quote(), view.desktopMediaId(), view.mobileMediaId(), view.imageAlt(),
				view.decorativeImage(), view.focalPoint(), ContentLinkResponse.from(view.link()),
				view.position(), view.status(), view.publishedFrom(), view.publishedUntil(),
				view.version(), view.createdAt(), view.updatedAt(), view.createdBy(), view.updatedBy());
	}
}
