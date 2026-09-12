package com.spacefit.storefrontcontent.domain.home;

import com.spacefit.storefrontcontent.domain.DomainValidationException;

/** Sinaliza a violação de uma regra do domínio de conteúdo da vitrine representada por {@code InvalidSectionOrderException}. */
public final class InvalidSectionOrderException extends DomainValidationException {

	/** Inicializa {@code InvalidSectionOrderException} e valida as invariantes necessárias. */
	public InvalidSectionOrderException(String message) {
		super(message);
	}
}
