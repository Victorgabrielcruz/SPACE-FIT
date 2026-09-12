package com.spacefit.storefrontcontent.domain;

/** Sinaliza a violação de uma regra do domínio de conteúdo da vitrine representada por {@code ContentPublicationStateException}. */
public final class ContentPublicationStateException extends StorefrontContentDomainException {

	/** Inicializa {@code ContentPublicationStateException} e valida as invariantes necessárias. */
	public ContentPublicationStateException(String message) {
		super(message);
	}
}
