package com.spacefit.order;

import java.time.Instant;
import java.util.UUID;

/** Registered intention only. Decision/effect evidence is delivered by subsequent Tasks. */
public record CancellationView(UUID cancellationId, UUID orderId, Instant requestedAt,
        boolean localDecisionConfirmed, boolean refundSatisfied, boolean stockSatisfied,
        boolean notificationIntentionRecorded, boolean completed) { }
