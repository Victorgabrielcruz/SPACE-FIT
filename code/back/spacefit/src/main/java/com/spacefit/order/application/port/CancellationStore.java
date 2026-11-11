package com.spacefit.order.application.port;

import com.spacefit.order.domain.CancellationProcess;
import java.util.Optional;
import java.time.Instant;
import java.util.UUID;

public interface CancellationStore {
    Optional<LockedOrder> lockOwned(UUID orderId, UUID customerId);
    Optional<CancellationProcess> findOwned(UUID orderId, UUID customerId);
    Optional<CancellationProcess> findByOrder(UUID orderId);
    void insert(CancellationProcess process);
    void confirm(CancellationProcess process, Instant at, UUID actorId, UUID correlationId);

    record LockedOrder(String status, String paymentStatus, boolean legacyLifecycle) {
        public boolean acceptsIntention() {
            return "IN_PREPARATION".equals(status) && "APPROVED".equals(paymentStatus) && !legacyLifecycle;
        }
    }
}
