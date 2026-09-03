package com.spacefit.catalog.infrastructure.integration;

import com.spacefit.shared.AuditApi;
import com.spacefit.shared.AuditCommand;
import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import com.spacefit.shared.CorrelationContext;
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

class CatalogTechnicalContextTest {
	@Test
	void derivesActorAndForwardsAuditThroughSharedBoundaries() {
		CurrentActor currentActor = mock(CurrentActor.class);
		AuditApi audit = mock(AuditApi.class);
		UUID actorId = UUID.randomUUID();
		UUID resourceId = UUID.randomUUID();
		UUID correlationId = UUID.randomUUID();
		when(currentActor.find()).thenReturn(Optional.of(new CurrentActorView(actorId, Set.of("CATALOG_WRITE"))));
		CorrelationContext correlations = mock(CorrelationContext.class);
		when(correlations.correlationId()).thenReturn(correlationId);
		CatalogTechnicalContext context = new CatalogTechnicalContext(currentActor, audit, correlations);

		context.audit("PRODUCT_PRICE_CHANGED", "PRODUCT", resourceId, Map.of("previousPrice", "10.00"));

		ArgumentCaptor<AuditCommand> command = ArgumentCaptor.forClass(AuditCommand.class);
		verify(audit).record(command.capture());
		assertEquals(actorId, command.getValue().actorId());
		assertEquals(resourceId.toString(), command.getValue().resourceId());
		assertEquals(correlationId, command.getValue().correlationId());
	}
}
