package com.spacefit.order;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Internal delivery fact; future durable consumers must use the Modulith Registry. */
public record OrderDeliveredEvent(UUID eventId, UUID orderId, UUID actorId,
        UUID correlationId, Instant occurredAt) {
    public OrderDeliveredEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(orderId);
        Objects.requireNonNull(actorId); Objects.requireNonNull(correlationId);
        Objects.requireNonNull(occurredAt);
    }
}
