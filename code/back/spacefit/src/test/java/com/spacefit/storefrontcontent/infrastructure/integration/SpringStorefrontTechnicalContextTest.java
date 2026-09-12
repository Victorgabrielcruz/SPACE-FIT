package com.spacefit.storefrontcontent.infrastructure.integration;

import com.spacefit.shared.AuditApi;
import com.spacefit.shared.AuditCommand;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Documenta os cenários automatizados de {@code SpringStorefrontTechnicalContextTest}. */
class SpringStorefrontTechnicalContextTest {

	/** Verifica o comportamento descrito pelo cenário {@code derivesAuditIdentityAndCorrelationWithoutCallerControlledFields}. */
	@Test
	void derivesAuditIdentityAndCorrelationWithoutCallerControlledFields() {
		UUID actorId = UUID.randomUUID();
		UUID correlationId = UUID.randomUUID();
		CurrentActor actors = mock(CurrentActor.class);
		when(actors.find()).thenReturn(Optional.of(new CurrentActorView(actorId,
				Set.of("STOREFRONT_CONTENT_PUBLISH"))));
		CorrelationContext correlations = mock(CorrelationContext.class);
		when(correlations.correlationId()).thenReturn(correlationId);
		AuditApi audit = mock(AuditApi.class);
		SpringStorefrontTechnicalContext context = new SpringStorefrontTechnicalContext(
				actors, audit, correlations);

		context.audit("STOREFRONT_HERO_PUBLISHED", "HeroBanner", "hero-id",
				Map.of("status", "PUBLISHED"));

		ArgumentCaptor<AuditCommand> command = ArgumentCaptor.forClass(AuditCommand.class);
		verify(audit).record(command.capture());
		assertEquals(actorId, command.getValue().actorId());
		assertEquals(correlationId, command.getValue().correlationId());
		assertEquals(Map.of("status", "PUBLISHED"), command.getValue().metadata());
	}
}
