package com.spacefit.catalog.infrastructure.integration;

import com.spacefit.shared.AuditApi;
import com.spacefit.shared.AuditCommand;
import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/** Bridges Catalog to the technical identity boundaries without exposing Spring Security. */
@Component
public class CatalogTechnicalContext {

	private final CurrentActor currentActor;
	private final AuditApi audit;

	public CatalogTechnicalContext(CurrentActor currentActor, AuditApi audit) {
		this.currentActor = currentActor;
		this.audit = audit;
	}

	public CurrentActorView requireActor() {
		return currentActor.find().orElseThrow(() -> new IllegalStateException("Authenticated actor is required"));
	}

	public void audit(String action, String resourceType, UUID resourceId,
			UUID correlationId, Map<String, String> metadata) {
		audit.record(new AuditCommand(requireActor().userId(), action, resourceType,
				resourceId.toString(), correlationId, metadata));
	}
}
