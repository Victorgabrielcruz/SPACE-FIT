package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record StockReleasedEvent(UUID eventId, String eventType, Instant occurredAt,
		UUID correlationId, UUID aggregateId, int version,
		StockReleasedPayload payload) implements CatalogEvent {
	public static final String EVENT_TYPE = "StockReleased";
	public static final int SCHEMA_VERSION = 1;

	public StockReleasedEvent {
		payload = Objects.requireNonNull(payload, "StockReleased payload is required");
		CatalogEventSupport.validate(eventId, eventType, occurredAt, correlationId, aggregateId,
				version, payload, EVENT_TYPE, payload.reservationId());
		if (!occurredAt.equals(payload.releasedAt())) {
			throw new IllegalArgumentException("Event timestamp must match release timestamp");
		}
	}

	public static StockReleasedEvent create(UUID eventId, UUID correlationId,
			StockReleasedPayload payload) {
		return new StockReleasedEvent(eventId, EVENT_TYPE, payload.releasedAt(), correlationId,
				payload.reservationId(), SCHEMA_VERSION, payload);
	}
}
