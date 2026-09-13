package com.spacefit.storefrontcontent.infrastructure.integration;

import com.spacefit.shared.AuditApi;
import com.spacefit.shared.AuditCommand;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentActor;
import com.spacefit.storefrontcontent.application.port.StorefrontTechnicalContext;
import org.springframework.security.access.AccessDeniedException;

import java.util.Map;
import java.util.UUID;

/** Adapta identidade, correlação e auditoria compartilhadas ao contrato da aplicação. */
public final class SpringStorefrontTechnicalContext implements StorefrontTechnicalContext {

	private final CurrentActor actors;
	private final AuditApi audit;
	private final CorrelationContext correlations;

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	public SpringStorefrontTechnicalContext(CurrentActor actors, AuditApi audit,
			CorrelationContext correlations) {
		this.actors = actors;
		this.audit = audit;
		this.correlations = correlations;
	}

	/** {@inheritDoc} */
	@Override
	public UUID requireActorId() {
		return actors.find().map(actor -> actor.userId())
				.orElseThrow(() -> new AccessDeniedException("An authenticated actor is required"));
	}

	/** {@inheritDoc} */
	@Override public UUID correlationId() { return correlations.correlationId(); }

	/** {@inheritDoc} */
	@Override
	public void audit(String action, String resourceType, String resourceId,
			Map<String, String> metadata) {
		audit.record(new AuditCommand(requireActorId(), action, resourceType, resourceId,
				correlationId(), metadata));
	}
}
