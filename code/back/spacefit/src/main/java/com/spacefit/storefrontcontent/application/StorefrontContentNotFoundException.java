package com.spacefit.storefrontcontent.application;

import com.spacefit.storefrontcontent.domain.StorefrontContentDomainException;

import java.util.UUID;

/** Sinaliza a falha de aplicação representada por {@code StorefrontContentNotFoundException}. */
public class StorefrontContentNotFoundException extends StorefrontContentDomainException {

	/** Cria o serviço e recebe explicitamente todas as dependências exigidas pelo caso de uso. */
	public StorefrontContentNotFoundException(String resource, UUID id) {
		super(resource + " was not found: " + id);
	}

	/** Cria o serviço e recebe explicitamente todas as dependências exigidas pelo caso de uso. */
	public StorefrontContentNotFoundException(String resource) {
		super(resource + " was not found");
	}
}
