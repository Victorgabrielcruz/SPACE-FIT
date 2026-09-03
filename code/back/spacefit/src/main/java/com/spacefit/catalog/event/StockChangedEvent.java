package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record StockChangedEvent(UUID eventId, String eventType, Instant occurredAt,
		UUID correlationId, UUID aggregateId, int version,
		StockChangedPayload payload) implements CatalogEvent {
	public static final String EVENT_TYPE = "StockChanged";
	public static final int SCHEMA_VERSION = 1;

	public StockChangedEvent {
		payload = Objects.requireNonNull(payload, "StockChanged payload is required");
		CatalogEventSupport.validate(eventId, eventType, occurredAt, correlationId, aggregateId,
				version, payload, EVENT_TYPE, aggregateId);
		if (!occurredAt.equals(payload.changedAt())) {
			throw new IllegalArgumentException("Event timestamp must match stock change timestamp");
		}
	}

	public static StockChangedEvent create(UUID eventId, UUID correlationId,
			UUID stockId, StockChangedPayload payload) {
		return new StockChangedEvent(eventId, EVENT_TYPE, payload.changedAt(), correlationId,
				stockId, SCHEMA_VERSION, payload);
	}
}
