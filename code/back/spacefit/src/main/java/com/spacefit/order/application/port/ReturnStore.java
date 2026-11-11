package com.spacefit.order.application.port;

import com.spacefit.order.domain.ReturnProcess;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Internal persistence boundary. Operational callers establish permission and evidence before writing. */
public interface ReturnStore {
    Optional<ReturnProcess> find(UUID orderId, UUID returnId);

    ReturnProcess open(UUID orderId, UUID returnId, UUID customerId, ReturnProcess.Category category,
                       List<RequestedItem> items, Transition request);

    ReturnProcess review(UUID orderId, UUID returnId, UUID reasonId, Transition transition);

    /** Called within the administrative command diary, which owns replay identity. */
    ReturnProcess startReview(UUID orderId, UUID returnId, UUID reasonId, Transition transition);

    ReturnProcess authorize(UUID orderId, UUID returnId, Transition transition);

    ReturnProcess withdrawItem(UUID orderId, UUID returnId, UUID itemId, UUID customerId,
                               Map<UUID, PhysicalEvidence> evidenceByItem, Transition transition);

    ReturnProcess withdraw(UUID orderId, UUID returnId, UUID customerId, Map<UUID, PhysicalEvidence> evidenceByItem,
                           Transition transition);

    record RequestedItem(UUID orderItemId, long quantity) {
        public RequestedItem {
            Objects.requireNonNull(orderItemId);
            if (quantity <= 0) throw new IllegalArgumentException("Return quantity must be positive");
        }
    }

    record Transition(UUID actorId, UUID correlationId) {
        public Transition {
            Objects.requireNonNull(actorId);
            Objects.requireNonNull(correlationId);
        }
    }

    record PhysicalEvidence(UUID id, UUID itemId, PhysicalFinding finding) {
        public PhysicalEvidence {
            Objects.requireNonNull(id);
            Objects.requireNonNull(itemId);
            Objects.requireNonNull(finding);
        }
    }

    enum PhysicalFinding { ABSENCE_VERIFIED, ARRIVAL_KNOWN, LINK_UNCERTAIN }
}
