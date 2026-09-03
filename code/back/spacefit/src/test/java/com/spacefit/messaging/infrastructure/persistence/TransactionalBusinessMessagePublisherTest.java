package com.spacefit.messaging.infrastructure.persistence;

import com.spacefit.messaging.EventEnvelope;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class TransactionalBusinessMessagePublisherTest {

	@Test
	void preservesMetadataAssignedByTheOwningModuleInTheOutbox() {
		OutboundMessageRepository repository = mock(OutboundMessageRepository.class);
		ObjectMapper mapper = new ObjectMapper();
		Instant occurredAt = Instant.parse("2026-09-03T12:00:00Z");
		UUID eventId = UUID.randomUUID();
		UUID correlationId = UUID.randomUUID();
		UUID aggregateId = UUID.randomUUID();
		TransactionalBusinessMessagePublisher publisher = new TransactionalBusinessMessagePublisher(
				repository, mapper, Clock.fixed(occurredAt.plusSeconds(30), ZoneOffset.UTC));

		UUID result = publisher.publish(eventId, "StockChanged", 1, occurredAt,
				correlationId, aggregateId, Map.of("stockMovementId", UUID.randomUUID()));

		ArgumentCaptor<OutboundMessageEntity> saved = ArgumentCaptor.forClass(OutboundMessageEntity.class);
		verify(repository).save(saved.capture());
		EventEnvelope envelope = saved.getValue().envelope(mapper);
		assertEquals(eventId, result);
		assertEquals(eventId, envelope.eventId());
		assertEquals(occurredAt, envelope.occurredAt());
		assertEquals(correlationId, envelope.correlationId());
		assertEquals(aggregateId, envelope.aggregateId());
	}
}
