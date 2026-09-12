package com.spacefit.storefrontcontent.domain;

/** Sinaliza a violação de uma regra do domínio de conteúdo da vitrine representada por {@code InvalidPublicationWindowException}. */
public final class InvalidPublicationWindowException extends DomainValidationException {

	/** Inicializa {@code InvalidPublicationWindowException} e valida as invariantes necessárias. */
	public InvalidPublicationWindowException() {
		super("Publication start must precede publication end");
	}
}
