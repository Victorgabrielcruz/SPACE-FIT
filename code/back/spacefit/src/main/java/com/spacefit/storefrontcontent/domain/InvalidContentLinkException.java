package com.spacefit.storefrontcontent.domain;

/** Sinaliza a violação de uma regra do domínio de conteúdo da vitrine representada por {@code InvalidContentLinkException}. */
public final class InvalidContentLinkException extends DomainValidationException {

	/** Inicializa {@code InvalidContentLinkException} e valida as invariantes necessárias. */
	public InvalidContentLinkException(String message) {
		super(message);
	}
}
