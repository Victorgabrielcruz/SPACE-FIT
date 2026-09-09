package com.spacefit.storefrontcontent.infrastructure.event;

import com.spacefit.storefrontcontent.application.event.StorefrontHomeContentChanged;
import com.spacefit.storefrontcontent.application.port.StorefrontContentEventPublisher;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;
import java.util.UUID;

public final class SpringStorefrontContentEventPublisher implements StorefrontContentEventPublisher {

	private final ApplicationEventPublisher events;

	public SpringStorefrontContentEventPublisher(ApplicationEventPublisher events) {
		this.events = Objects.requireNonNull(events, "Application event publisher is required");
	}

	@Override
	public void homeContentChanged(UUID correlationId) {
		events.publishEvent(new StorefrontHomeContentChanged(correlationId));
	}
}
