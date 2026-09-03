package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ProductDeactivatedEvent(UUID eventId, String eventType, Instant occurredAt,
		UUID correlationId, UUID aggregateId, int version,
		ProductDeactivatedPayload payload) implements CatalogEvent {
	public static final String EVENT_TYPE = "ProductDeactivated";
	public static final int SCHEMA_VERSION = 1;

	public ProductDeactivatedEvent {
		payload = Objects.requireNonNull(payload, "ProductDeactivated payload is required");
		CatalogEventSupport.validate(eventId, eventType, occurredAt, correlationId, aggregateId,
				version, payload, EVENT_TYPE, payload.productId());
		if (!occurredAt.equals(payload.deactivatedAt())) {
			throw new IllegalArgumentException("Event timestamp must match deactivation timestamp");
		}
	}

	public static ProductDeactivatedEvent create(UUID eventId, UUID correlationId,
			ProductDeactivatedPayload payload) {
		return new ProductDeactivatedEvent(eventId, EVENT_TYPE, payload.deactivatedAt(), correlationId,
				payload.productId(), SCHEMA_VERSION, payload);
	}
}
