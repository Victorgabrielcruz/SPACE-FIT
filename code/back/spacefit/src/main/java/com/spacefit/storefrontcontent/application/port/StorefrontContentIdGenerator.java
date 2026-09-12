package com.spacefit.storefrontcontent.application.port;

import java.util.UUID;

/** Define a porta usada para gerar identificadores de conteúdo. */
public interface StorefrontContentIdGenerator {

	/** Gera um novo identificador opaco para uma entidade do módulo. */
	UUID generate();
}
