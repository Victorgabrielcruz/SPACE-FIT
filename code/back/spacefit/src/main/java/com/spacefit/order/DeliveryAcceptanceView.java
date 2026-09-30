package com.spacefit.order;

import java.time.Instant;

/** Historical server snapshot; intentionally excludes actor and correlation from customer responses. */
public record DeliveryAcceptanceView(String policyId, String version, String notice,
        boolean provisional, Instant acceptedAt) { }
