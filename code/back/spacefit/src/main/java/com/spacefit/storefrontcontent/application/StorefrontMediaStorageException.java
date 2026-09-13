package com.spacefit.storefrontcontent.application;

import com.spacefit.storefrontcontent.domain.StorefrontContentDomainException;

/** Sinaliza a falha de aplicação representada por {@code StorefrontMediaStorageException}. */
public final class StorefrontMediaStorageException extends StorefrontContentDomainException {
	/** Cria o serviço e recebe explicitamente todas as dependências exigidas pelo caso de uso. */
	public StorefrontMediaStorageException(String message, Throwable cause) { super(message, cause); }
}
