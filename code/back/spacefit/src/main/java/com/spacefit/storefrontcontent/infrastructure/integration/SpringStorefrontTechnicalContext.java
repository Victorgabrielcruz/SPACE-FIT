package com.spacefit.storefrontcontent.infrastructure.integration;

import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentActor;
import com.spacefit.storefrontcontent.application.port.StorefrontTechnicalContext;
import org.springframework.security.access.AccessDeniedException;

import java.util.UUID;

public final class SpringStorefrontTechnicalContext implements StorefrontTechnicalContext {

	private final CurrentActor actors;
	private final CorrelationContext correlations;

	public SpringStorefrontTechnicalContext(CurrentActor actors, CorrelationContext correlations) {
		this.actors = actors;
		this.correlations = correlations;
	}

	@Override
	public UUID requireActorId() {
		return actors.find().map(actor -> actor.userId())
				.orElseThrow(() -> new AccessDeniedException("An authenticated actor is required"));
	}

	@Override public UUID correlationId() { return correlations.correlationId(); }
}
