package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record StockReservedEvent(UUID eventId, String eventType, Instant occurredAt,
		UUID correlationId, UUID aggregateId, int version,
		StockReservedPayload payload) implements CatalogEvent {
	public static final String EVENT_TYPE = "StockReserved";
	public static final int SCHEMA_VERSION = 1;

	public StockReservedEvent {
		payload = Objects.requireNonNull(payload, "StockReserved payload is required");
		CatalogEventSupport.validate(eventId, eventType, occurredAt, correlationId, aggregateId,
				version, payload, EVENT_TYPE, payload.reservationId());
		if (!occurredAt.equals(payload.reservedAt())) {
			throw new IllegalArgumentException("Event timestamp must match reservation timestamp");
		}
	}

	public static StockReservedEvent create(UUID eventId, UUID correlationId,
			StockReservedPayload payload) {
		return new StockReservedEvent(eventId, EVENT_TYPE, payload.reservedAt(), correlationId,
				payload.reservationId(), SCHEMA_VERSION, payload);
	}
}
