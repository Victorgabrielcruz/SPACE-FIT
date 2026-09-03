package com.spacefit.catalog.infrastructure.integration;

import com.spacefit.catalog.application.port.CatalogSecurityContext;
import com.spacefit.shared.AuditApi;
import com.spacefit.shared.AuditCommand;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/** Bridges Catalog to the technical identity boundaries without exposing Spring Security. */
@Component
public class CatalogTechnicalContext implements CatalogSecurityContext {

	private final CurrentActor currentActor;
	private final AuditApi audit;
	private final CorrelationContext correlations;

	public CatalogTechnicalContext(CurrentActor currentActor, AuditApi audit, CorrelationContext correlations) {
		this.currentActor = currentActor;
		this.audit = audit;
		this.correlations = correlations;
	}

	public CurrentActorView requireActor() {
		return currentActor.find().orElseThrow(() -> new IllegalStateException("Authenticated actor is required"));
	}

	@Override
	public UUID requireActorId() {
		return requireActor().userId();
	}

	@Override
	public void audit(String action, String resourceType, UUID resourceId, Map<String, String> metadata) {
		audit.record(new AuditCommand(requireActor().userId(), action, resourceType,
				resourceId.toString(), correlations.correlationId(), metadata));
	}
}
