package com.spacefit.storefrontcontent.domain;

/** Sinaliza a violação de uma regra do domínio de conteúdo da vitrine representada por {@code StorefrontContentDomainException}. */
public abstract class StorefrontContentDomainException extends RuntimeException {

	/** Inicializa {@code StorefrontContentDomainException} e valida as invariantes necessárias. */
	protected StorefrontContentDomainException(String message) {
		super(message);
	}

	/** Inicializa {@code StorefrontContentDomainException} e valida as invariantes necessárias. */
	protected StorefrontContentDomainException(String message, Throwable cause) {
		super(message, cause);
	}
}
