package com.spacefit.messaging.infrastructure.persistence;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.spacefit.messaging.BusinessMessagePublisher;
import com.spacefit.messaging.EventEnvelope;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Component
class TransactionalBusinessMessagePublisher implements BusinessMessagePublisher {

	private final OutboundMessageRepository messages;
	private final ObjectMapper mapper;
	private final Clock clock;

	TransactionalBusinessMessagePublisher(OutboundMessageRepository messages, ObjectMapper mapper, Clock clock) {
		this.messages = messages;
		this.mapper = mapper;
		this.clock = clock;
	}

	@Override
	@Transactional
	public UUID publish(String eventType, int version, UUID correlationId, UUID aggregateId, Object payload) {
		return publish(UUID.randomUUID(), eventType, version, clock.instant(),
				correlationId, aggregateId, payload);
	}

	@Override
	@Transactional
	public UUID publish(UUID eventId, String eventType, int version, Instant occurredAt,
			UUID correlationId, UUID aggregateId, Object payload) {
		Objects.requireNonNull(payload, "Message payload is required");
		JsonNode tree = mapper.valueToTree(payload);
		EventEnvelope envelope = new EventEnvelope(eventId, eventType, version, occurredAt,
				correlationId, aggregateId, tree);
		try {
			messages.save(new OutboundMessageEntity(envelope, mapper.writeValueAsString(tree)));
		} catch (JacksonException exception) {
			throw new IllegalArgumentException("Message payload cannot be serialized", exception);
		}
		return envelope.eventId();
	}
}
