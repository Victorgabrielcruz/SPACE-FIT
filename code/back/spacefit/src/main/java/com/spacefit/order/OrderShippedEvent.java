package com.spacefit.order;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Internal fact published in the same transaction as shipment and audit. */
public record OrderShippedEvent(UUID eventId, UUID orderId, UUID actorId,
        UUID correlationId, Instant occurredAt) {
    public OrderShippedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(orderId);
        Objects.requireNonNull(actorId); Objects.requireNonNull(correlationId);
        Objects.requireNonNull(occurredAt);
    }
}
