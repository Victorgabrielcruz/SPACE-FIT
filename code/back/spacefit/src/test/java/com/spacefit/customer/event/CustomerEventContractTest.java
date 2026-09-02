package com.spacefit.customer.event;

import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CustomerEventContractTest {

	private static final Set<String> FORBIDDEN_NAME_FRAGMENTS = Set.of(
			"name", "phone", "address", "postal", "street", "password", "session",
			"cookie", "secret", "token", "credential");

	@Test
	void createsVersionOneEnvelopeWithMinimalPayload() {
		UUID eventId = UUID.randomUUID();
		UUID correlationId = UUID.randomUUID();
		UUID customerId = UUID.randomUUID();
		UUID userId = UUID.randomUUID();
		Instant createdAt = Instant.parse("2026-09-02T12:00:00Z");

		CustomerCreatedEvent event = CustomerCreatedEvent.create(
				eventId, correlationId, customerId, userId, createdAt);

		assertEquals(eventId, event.eventId());
		assertEquals("CustomerCreated", event.eventType());
		assertEquals(createdAt, event.occurredAt());
		assertEquals(correlationId, event.correlationId());
		assertEquals(customerId, event.aggregateId());
		assertEquals(1, event.version());
		assertEquals(new CustomerCreatedPayload(customerId, userId, createdAt), event.payload());
	}

	@Test
	void payloadDoesNotExposeUnnecessaryPersonalData() {
		Set<String> fields = Arrays.stream(CustomerCreatedPayload.class.getRecordComponents())
				.map(RecordComponent::getName)
				.collect(Collectors.toSet());

		assertEquals(Set.of("customerId", "userId", "createdAt"), fields);
		for (String field : fields) {
			String normalized = field.toLowerCase();
			assertFalse(FORBIDDEN_NAME_FRAGMENTS.stream().anyMatch(normalized::contains));
		}
	}

	@Test
	void rejectsEnvelopeThatDoesNotMatchItsPayload() {
		Instant now = Instant.parse("2026-09-02T12:00:00Z");
		CustomerCreatedPayload payload = new CustomerCreatedPayload(
				UUID.randomUUID(), UUID.randomUUID(), now);

		assertThrows(IllegalArgumentException.class, () -> new CustomerCreatedEvent(
				UUID.randomUUID(), "CustomerUpdated", now, UUID.randomUUID(),
				payload.customerId(), 1, payload));
		assertThrows(IllegalArgumentException.class, () -> new CustomerCreatedEvent(
				UUID.randomUUID(), "CustomerCreated", now, UUID.randomUUID(),
				UUID.randomUUID(), 1, payload));
		assertThrows(IllegalArgumentException.class, () -> new CustomerCreatedEvent(
				UUID.randomUUID(), "CustomerCreated", now, UUID.randomUUID(),
				payload.customerId(), 2, payload));
	}

	@Test
	void updateEventsRemainUndefinedWithoutConsumers() {
		assertThrows(ClassNotFoundException.class,
				() -> Class.forName("com.spacefit.customer.event.CustomerUpdatedEvent"));
		assertThrows(ClassNotFoundException.class,
				() -> Class.forName("com.spacefit.customer.event.AddressUpdatedEvent"));
	}
}
