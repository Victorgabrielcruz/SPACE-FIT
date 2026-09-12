package com.spacefit.storefrontcontent.api.admin;

import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.ContentLinkType;

import java.util.UUID;

/** Representa a resposta HTTP imutável {@code ContentLinkResponse}, sem expor detalhes internos do domínio. */
public record ContentLinkResponse(ContentLinkType type, UUID targetId, String internalPath,
		String ctaLabel) {

	/** Converte a projeção da aplicação no contrato público correspondente. */
	public static ContentLinkResponse from(ContentLink link) {
		return new ContentLinkResponse(link.type(), link.targetId(), link.internalPath(), link.ctaLabel());
	}
}
