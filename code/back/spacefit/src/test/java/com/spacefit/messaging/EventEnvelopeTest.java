package com.spacefit.messaging;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.node.JsonNodeFactory;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EventEnvelopeTest {

	@Test
	void acceptsVersionedBusinessEventNamesAndObjectPayloads() {
		EventEnvelope envelope = new EventEnvelope(UUID.randomUUID(),
				RegistrationMessageTypes.CUSTOMER_REGISTRATION_REQUESTED, 1, Instant.now(),
				UUID.randomUUID(), UUID.randomUUID(), JsonNodeFactory.instance.objectNode());

		assertEquals(1, envelope.version());
	}

	@Test
	void rejectsInvalidTypeVersionAndNonObjectPayload() {
		assertThrows(IllegalArgumentException.class, () -> envelope("invalid type", 1,
				JsonNodeFactory.instance.objectNode()));
		assertThrows(IllegalArgumentException.class, () -> envelope("valid.type", 0,
				JsonNodeFactory.instance.objectNode()));
		assertThrows(IllegalArgumentException.class, () -> envelope("valid.type", 1,
				JsonNodeFactory.instance.textNode("secret")));
	}

	private EventEnvelope envelope(String type, int version, tools.jackson.databind.JsonNode payload) {
		return new EventEnvelope(UUID.randomUUID(), type, version, Instant.now(), UUID.randomUUID(),
				UUID.randomUUID(), payload);
	}
}
