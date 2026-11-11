package com.spacefit.order.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record ReturnProcess(UUID id, UUID orderId, Category category, Status status,
                            UUID requestedBy, Instant requestedAt, List<Item> items) {
    public ReturnProcess {
        Objects.requireNonNull(id);
        Objects.requireNonNull(orderId);
        Objects.requireNonNull(category);
        Objects.requireNonNull(status);
        Objects.requireNonNull(requestedBy);
        Objects.requireNonNull(requestedAt);
        items = List.copyOf(items);
        if (items.isEmpty() || items.stream().map(Item::id).distinct().count() != items.size()
                || items.stream().map(Item::orderItemId).distinct().count() != items.size()) {
            throw new IllegalArgumentException("Return must contain distinct order items");
        }
        boolean allWithdrawn = items.stream().allMatch(item -> item.status() == ItemStatus.WITHDRAWN);
        if (status == Status.WITHDRAWN && !allWithdrawn
                || allWithdrawn && status != Status.WITHDRAWN && status != Status.UNDER_REVIEW
                || status == Status.REQUESTED && items.stream().anyMatch(Item::usesEligibility)
                || status == Status.AWAITING_RETURN && items.stream().anyMatch(item -> item.status() == ItemStatus.REQUESTED)) {
            throw new IllegalArgumentException("Return status does not match its items");
        }
    }

    public enum Category { RIGHT_OF_WITHDRAWAL, DEFECT_OR_NONCONFORMITY, COMMERCIAL }

    public enum Status { REQUESTED, UNDER_REVIEW, AWAITING_RETURN, WITHDRAWN }

    public enum ItemStatus { REQUESTED, AWAITING_RETURN, RECEIVED, WITHDRAWN }

    public record Item(UUID id, UUID orderItemId, long quantity, ItemStatus status) {
        public Item {
            Objects.requireNonNull(id);
            Objects.requireNonNull(orderItemId);
            Objects.requireNonNull(status);
            if (quantity <= 0) throw new IllegalArgumentException("Return quantity must be positive");
        }

        public boolean usesEligibility() {
            return status == ItemStatus.AWAITING_RETURN || status == ItemStatus.RECEIVED;
        }
    }
}
