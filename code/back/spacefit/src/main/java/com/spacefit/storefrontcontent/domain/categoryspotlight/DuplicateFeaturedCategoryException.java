package com.spacefit.storefrontcontent.domain.categoryspotlight;

import com.spacefit.storefrontcontent.domain.StorefrontContentDomainException;

/** Sinaliza a violação de uma regra do domínio de conteúdo da vitrine representada por {@code DuplicateFeaturedCategoryException}. */
public final class DuplicateFeaturedCategoryException extends StorefrontContentDomainException {

	/** Inicializa {@code DuplicateFeaturedCategoryException} e valida as invariantes necessárias. */
	public DuplicateFeaturedCategoryException() {
		super("A category can be featured only once on the home page");
	}
}
