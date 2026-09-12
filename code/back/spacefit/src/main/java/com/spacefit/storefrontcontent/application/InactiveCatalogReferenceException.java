package com.spacefit.storefrontcontent.application;

import com.spacefit.storefrontcontent.domain.StorefrontContentDomainException;

import java.util.UUID;

/** Sinaliza a falha de aplicação representada por {@code InactiveCatalogReferenceException}. */
public final class InactiveCatalogReferenceException extends StorefrontContentDomainException {

	/** Cria o serviço e recebe explicitamente todas as dependências exigidas pelo caso de uso. */
	public InactiveCatalogReferenceException(String type, UUID id) {
		super("Active Catalog " + type + " was not found: " + id);
	}
}
