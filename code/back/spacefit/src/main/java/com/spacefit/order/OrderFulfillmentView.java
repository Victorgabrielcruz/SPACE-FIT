package com.spacefit.order;

import java.time.Instant;
import java.util.UUID;

/** Public fulfillment projection; audit actors and correlations are not exposed to customers. */
public record OrderFulfillmentView(UUID orderId, String status, Instant inPreparationAt,
        Instant shippedAt, Instant deliveredAt) { }
