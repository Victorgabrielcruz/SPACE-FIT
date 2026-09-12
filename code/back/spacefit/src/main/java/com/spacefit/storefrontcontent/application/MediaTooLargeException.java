package com.spacefit.storefrontcontent.application;

import com.spacefit.storefrontcontent.domain.StorefrontContentDomainException;

/** Sinaliza a falha de aplicação representada por {@code MediaTooLargeException}. */
public final class MediaTooLargeException extends StorefrontContentDomainException {
	/** Cria o serviço e recebe explicitamente todas as dependências exigidas pelo caso de uso. */
	public MediaTooLargeException() { super("Media file exceeds the maximum allowed size"); }
}
