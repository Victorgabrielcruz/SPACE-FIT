package com.spacefit.messaging.infrastructure.consumer;

import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.MessageHandler;
import com.spacefit.messaging.infrastructure.persistence.ProcessedMessageRepository;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.node.JsonNodeFactory;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MessageHandlerInvokerTest {

	@Test
	void duplicateEventIsAcknowledgedWithoutRepeatingTheHandler() {
		ProcessedMessageRepository processed = mock(ProcessedMessageRepository.class);
		when(processed.existsById(any())).thenReturn(true);
		MessageHandler handler = mock(MessageHandler.class);
		when(handler.consumerName()).thenReturn("reporting-v1");

		new MessageHandlerInvoker(processed, fixedClock()).invoke(handler, envelope());

		verify(handler, never()).handle(any());
		verify(processed, never()).saveAndFlush(any());
	}

	@Test
	void successfulHandlerAndIdempotencyMarkerShareTheInvocation() {
		ProcessedMessageRepository processed = mock(ProcessedMessageRepository.class);
		MessageHandler handler = mock(MessageHandler.class);
		when(handler.consumerName()).thenReturn("reporting-v1");
		EventEnvelope envelope = envelope();

		new MessageHandlerInvoker(processed, fixedClock()).invoke(handler, envelope);

		verify(handler).handle(envelope);
		verify(processed).saveAndFlush(any());
	}

	private EventEnvelope envelope() {
		return new EventEnvelope(UUID.randomUUID(), "customer.registered", 1,
				Instant.parse("2026-09-02T15:00:00Z"), UUID.randomUUID(), UUID.randomUUID(),
				JsonNodeFactory.instance.objectNode());
	}

	private Clock fixedClock() {
		return Clock.fixed(Instant.parse("2026-09-02T15:00:00Z"), ZoneOffset.UTC);
	}
}
