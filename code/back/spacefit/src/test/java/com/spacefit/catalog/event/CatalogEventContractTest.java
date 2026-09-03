package com.spacefit.catalog.event;

import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CatalogEventContractTest {

	private static final Instant NOW = Instant.parse("2026-09-03T12:00:00Z");
	private static final Set<Class<?>> PAYLOADS = Set.of(ProductCreatedPayload.class,
			ProductActivatedPayload.class, ProductDeactivatedPayload.class,
			StockReservedPayload.class, StockReleasedPayload.class, StockChangedPayload.class,
			StockReservationItemPayload.class);

	@Test
	void exposesTheSixDocumentedVersionOneContracts() {
		UUID eventId = UUID.randomUUID();
		UUID correlationId = UUID.randomUUID();
		UUID productId = UUID.randomUUID();
		ProductCreatedEvent created = ProductCreatedEvent.create(eventId, correlationId,
				new ProductCreatedPayload(productId, UUID.randomUUID(), "Camiseta", "Space Fit",
						true, 0, NOW));

		assertEquals(eventId, created.eventId());
		assertEquals("ProductCreated", created.eventType());
		assertEquals(1, created.version());
		assertEquals(productId, created.aggregateId());
		assertEquals(correlationId, created.correlationId());

		assertEquals(Set.of("ProductCreated", "ProductActivated", "ProductDeactivated",
				"StockReserved", "StockReleased", "StockChanged"), Set.of(
				ProductCreatedEvent.EVENT_TYPE, ProductActivatedEvent.EVENT_TYPE,
				ProductDeactivatedEvent.EVENT_TYPE, StockReservedEvent.EVENT_TYPE,
				StockReleasedEvent.EVENT_TYPE, StockChangedEvent.EVENT_TYPE));
	}

	@Test
	void stockChangedCarriesMovementIdentityAndConsistentSnapshots() {
		UUID movementId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		StockChangedPayload payload = new StockChangedPayload(movementId, variantId,
				"RESERVATION", 2, 10, 10, 1, 3, 7, 2,
				"ORDER", UUID.randomUUID(), NOW);
		StockChangedEvent event = StockChangedEvent.create(UUID.randomUUID(), UUID.randomUUID(),
				UUID.randomUUID(), payload);

		assertEquals(movementId, event.payload().stockMovementId());
		assertEquals(7, event.payload().availableQuantity());
		assertThrows(IllegalArgumentException.class, () -> new StockChangedPayload(
				movementId, variantId, "ENTRY", 2, 0, 2, 0, 0, 99, 0,
				null, null, NOW));
	}

	@Test
	void reservationPayloadIsImmutableAndRejectsEmptyItems() {
		var item = new StockReservationItemPayload(UUID.randomUUID(), 1);
		var mutable = new java.util.ArrayList<>(List.of(item));
		StockReservedPayload payload = new StockReservedPayload(UUID.randomUUID(), "ORDER",
				UUID.randomUUID(), mutable, NOW);
		mutable.clear();

		assertEquals(1, payload.items().size());
		assertThrows(UnsupportedOperationException.class, () -> payload.items().clear());
		assertThrows(IllegalArgumentException.class, () -> new StockReservedPayload(
				UUID.randomUUID(), "ORDER", UUID.randomUUID(), List.of(), NOW));
	}

	@Test
	void payloadsNeverExposeCostOrPersistenceTypes() {
		for (Class<?> payload : PAYLOADS) {
			Set<String> fields = Arrays.stream(payload.getRecordComponents())
					.map(RecordComponent::getName).collect(Collectors.toSet());
			assertFalse(fields.stream().map(String::toLowerCase)
					.anyMatch(name -> name.contains("cost") || name.contains("entity")
							|| name.contains("repository")), payload.getName());
		}
	}

	@Test
	void rejectsEnvelopeMetadataThatDoesNotMatchThePayload() {
		ProductCreatedPayload payload = new ProductCreatedPayload(UUID.randomUUID(), UUID.randomUUID(),
				"Produto", null, true, 0, NOW);
		assertThrows(IllegalArgumentException.class, () -> new ProductCreatedEvent(UUID.randomUUID(),
				"WrongType", NOW, UUID.randomUUID(), payload.productId(), 1, payload));
		assertThrows(IllegalArgumentException.class, () -> new ProductCreatedEvent(UUID.randomUUID(),
				ProductCreatedEvent.EVENT_TYPE, NOW, UUID.randomUUID(), UUID.randomUUID(), 1, payload));
	}
}
