package com.spacefit.storefrontcontent.application.model;

import com.spacefit.storefrontcontent.domain.media.StorefrontMedia;

import java.time.Instant;
import java.util.UUID;

/** Transporta, de forma imutável, os dados de {@code StorefrontMediaAdminView} entre a API e a aplicação. */
public record StorefrontMediaAdminView(UUID id, String originalFileName, String contentType,
		long sizeBytes, int width, int height, String sha256, Instant createdAt, UUID createdBy) {

	/** Converte o objeto de domínio na projeção imutável correspondente. */
	public static StorefrontMediaAdminView from(StorefrontMedia media) {
		return new StorefrontMediaAdminView(media.id(), media.originalFileName(), media.contentType(),
				media.sizeBytes(), media.width(), media.height(), media.sha256(),
				media.createdAt(), media.createdBy());
	}
}
