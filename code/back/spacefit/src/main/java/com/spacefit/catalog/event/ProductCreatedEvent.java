package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ProductCreatedEvent(UUID eventId, String eventType, Instant occurredAt,
		UUID correlationId, UUID aggregateId, int version,
		ProductCreatedPayload payload) implements CatalogEvent {
	public static final String EVENT_TYPE = "ProductCreated";
	public static final int SCHEMA_VERSION = 1;

	public ProductCreatedEvent {
		payload = Objects.requireNonNull(payload, "ProductCreated payload is required");
		CatalogEventSupport.validate(eventId, eventType, occurredAt, correlationId, aggregateId,
				version, payload, EVENT_TYPE, payload.productId());
		if (!occurredAt.equals(payload.createdAt())) {
			throw new IllegalArgumentException("Event timestamp must match product creation timestamp");
		}
	}

	public static ProductCreatedEvent create(UUID eventId, UUID correlationId,
			ProductCreatedPayload payload) {
		return new ProductCreatedEvent(eventId, EVENT_TYPE, payload.createdAt(), correlationId,
				payload.productId(), SCHEMA_VERSION, payload);
	}
}
