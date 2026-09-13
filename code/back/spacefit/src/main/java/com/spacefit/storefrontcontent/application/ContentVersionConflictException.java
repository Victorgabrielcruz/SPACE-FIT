package com.spacefit.storefrontcontent.application;

import com.spacefit.storefrontcontent.domain.StorefrontContentDomainException;

/** Sinaliza a falha de aplicação representada por {@code ContentVersionConflictException}. */
public final class ContentVersionConflictException extends StorefrontContentDomainException {

	/** Cria o serviço e recebe explicitamente todas as dependências exigidas pelo caso de uso. */
	public ContentVersionConflictException(long expected, long actual) {
		super("Content version conflict: expected " + expected + " but found " + actual);
	}

	/** Cria o serviço e recebe explicitamente todas as dependências exigidas pelo caso de uso. */
	public ContentVersionConflictException() {
		super("Content was changed by another transaction");
	}
}
