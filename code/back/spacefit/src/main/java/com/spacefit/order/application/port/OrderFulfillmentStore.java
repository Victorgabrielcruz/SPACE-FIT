package com.spacefit.order.application.port;

import com.spacefit.order.OrderFulfillmentView;
import com.spacefit.order.OrderLifecycle;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface OrderFulfillmentStore {
    Optional<OrderFulfillmentView> lock(UUID orderId);
    void transition(UUID orderId, OrderLifecycle previous, OrderLifecycle next,
            Instant occurredAt, UUID actorId, UUID correlationId);
}
