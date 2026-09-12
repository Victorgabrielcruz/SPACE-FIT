package com.spacefit.storefrontcontent.infrastructure.event;

import com.spacefit.storefrontcontent.application.event.StorefrontHomeContentChanged;
import com.spacefit.storefrontcontent.application.port.StorefrontContentEventPublisher;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;
import java.util.UUID;

/** Publica eventos internos do módulo por meio do mecanismo de eventos do Spring. */
public final class SpringStorefrontContentEventPublisher implements StorefrontContentEventPublisher {

	private final ApplicationEventPublisher events;

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	public SpringStorefrontContentEventPublisher(ApplicationEventPublisher events) {
		this.events = Objects.requireNonNull(events, "Application event publisher is required");
	}

	/** {@inheritDoc} */
	@Override
	public void homeContentChanged(UUID correlationId) {
		events.publishEvent(new StorefrontHomeContentChanged(correlationId));
	}
}
