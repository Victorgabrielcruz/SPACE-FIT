package com.spacefit.catalog;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Order implements this port; Catalog never reads another module's tables.
 * Must lock Order and validate its committed decision inside the caller's transaction.
 * The compensation command never accepts a caller-created Cause.
 */
public interface CancellationStockAuthority {
    Optional<Cause> lockConfirmed(UUID orderId, UUID cancellationId);
    record Item(UUID variantId, long quantity) {}
    record Cause(UUID orderId, UUID cancellationId, UUID reservationId, UUID actorId,
            Instant confirmedAt, List<Item> items) {
        public Cause { items=List.copyOf(items); }
    }
}
