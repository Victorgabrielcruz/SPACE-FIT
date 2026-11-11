package com.spacefit.order.domain;

import com.spacefit.order.CancellationView;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Immutable identity and creation history, distinct from Order cancellation/Completion. */
public record CancellationProcess(UUID id, UUID orderId, UUID requestedBy,
        Instant requestedAt, UUID correlationId, Instant confirmedAt) {
    public CancellationProcess(UUID id, UUID orderId, UUID requestedBy, Instant requestedAt, UUID correlationId) {
        this(id, orderId, requestedBy, requestedAt, correlationId, null);
    }
    public CancellationProcess {
        Objects.requireNonNull(id); Objects.requireNonNull(orderId);
        Objects.requireNonNull(requestedBy); Objects.requireNonNull(requestedAt);
        Objects.requireNonNull(correlationId);
    }

    public CancellationView view() {
        return new CancellationView(id, orderId, requestedAt, confirmedAt != null, false, false, false, false);
    }
}
