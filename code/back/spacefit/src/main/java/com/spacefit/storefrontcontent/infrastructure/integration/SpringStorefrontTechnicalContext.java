package com.spacefit.storefrontcontent.infrastructure.integration;

import com.spacefit.shared.AuditApi;
import com.spacefit.shared.AuditCommand;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentActor;
import com.spacefit.storefrontcontent.application.port.StorefrontTechnicalContext;
import org.springframework.security.access.AccessDeniedException;

import java.util.Map;
import java.util.UUID;

public final class SpringStorefrontTechnicalContext implements StorefrontTechnicalContext {

	private final CurrentActor actors;
	private final AuditApi audit;
	private final CorrelationContext correlations;

	public SpringStorefrontTechnicalContext(CurrentActor actors, AuditApi audit,
			CorrelationContext correlations) {
		this.actors = actors;
		this.audit = audit;
		this.correlations = correlations;
	}

	@Override
	public UUID requireActorId() {
		return actors.find().map(actor -> actor.userId())
				.orElseThrow(() -> new AccessDeniedException("An authenticated actor is required"));
	}

	@Override public UUID correlationId() { return correlations.correlationId(); }

	@Override
	public void audit(String action, String resourceType, String resourceId,
			Map<String, String> metadata) {
		audit.record(new AuditCommand(requireActorId(), action, resourceType, resourceId,
				correlationId(), metadata));
	}
}
