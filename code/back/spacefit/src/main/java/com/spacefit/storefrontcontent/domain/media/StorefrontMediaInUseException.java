package com.spacefit.storefrontcontent.domain.media;

import com.spacefit.storefrontcontent.domain.StorefrontContentDomainException;

/** Sinaliza a violação de uma regra do domínio de conteúdo da vitrine representada por {@code StorefrontMediaInUseException}. */
public final class StorefrontMediaInUseException extends StorefrontContentDomainException {

	/** Inicializa {@code StorefrontMediaInUseException} e valida as invariantes necessárias. */
	public StorefrontMediaInUseException() {
		super("Referenced storefront media cannot be removed");
	}
}
