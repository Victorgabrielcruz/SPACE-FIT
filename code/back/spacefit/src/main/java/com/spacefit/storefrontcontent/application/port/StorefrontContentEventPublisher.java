package com.spacefit.storefrontcontent.application.port;

import java.util.UUID;

/** Define a porta de publicação dos eventos internos do módulo. */
public interface StorefrontContentEventPublisher {

	/** Publica a notificação interna de que a composição pública pode ter mudado. */
	void homeContentChanged(UUID correlationId);
}
