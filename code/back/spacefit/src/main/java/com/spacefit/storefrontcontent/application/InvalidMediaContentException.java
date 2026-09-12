package com.spacefit.storefrontcontent.application;

import com.spacefit.storefrontcontent.domain.StorefrontContentDomainException;

/** Sinaliza a falha de aplicação representada por {@code InvalidMediaContentException}. */
public final class InvalidMediaContentException extends StorefrontContentDomainException {
	/** Cria o serviço e recebe explicitamente todas as dependências exigidas pelo caso de uso. */
	public InvalidMediaContentException(String message) { super(message); }
}
