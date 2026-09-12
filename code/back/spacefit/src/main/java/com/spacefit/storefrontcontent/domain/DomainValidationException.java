package com.spacefit.storefrontcontent.domain;

/** Sinaliza a violação de uma regra do domínio de conteúdo da vitrine representada por {@code DomainValidationException}. */
public class DomainValidationException extends StorefrontContentDomainException {

	/** Inicializa {@code DomainValidationException} e valida as invariantes necessárias. */
	public DomainValidationException(String message) {
		super(message);
	}
}
