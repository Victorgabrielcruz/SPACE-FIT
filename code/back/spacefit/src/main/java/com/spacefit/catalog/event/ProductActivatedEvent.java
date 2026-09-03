package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ProductActivatedEvent(UUID eventId, String eventType, Instant occurredAt,
		UUID correlationId, UUID aggregateId, int version,
		ProductActivatedPayload payload) implements CatalogEvent {
	public static final String EVENT_TYPE = "ProductActivated";
	public static final int SCHEMA_VERSION = 1;

	public ProductActivatedEvent {
		payload = Objects.requireNonNull(payload, "ProductActivated payload is required");
		CatalogEventSupport.validate(eventId, eventType, occurredAt, correlationId, aggregateId,
				version, payload, EVENT_TYPE, payload.productId());
		if (!occurredAt.equals(payload.activatedAt())) {
			throw new IllegalArgumentException("Event timestamp must match activation timestamp");
		}
	}

	public static ProductActivatedEvent create(UUID eventId, UUID correlationId,
			ProductActivatedPayload payload) {
		return new ProductActivatedEvent(eventId, EVENT_TYPE, payload.activatedAt(), correlationId,
				payload.productId(), SCHEMA_VERSION, payload);
	}
}
