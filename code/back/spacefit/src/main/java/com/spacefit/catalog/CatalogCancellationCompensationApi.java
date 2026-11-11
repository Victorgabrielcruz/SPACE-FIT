package com.spacefit.catalog;

import java.util.List;
import java.util.UUID;

/** Internal business boundary. No caller-controlled quantities, variants, actor or stock deltas. */
public interface CatalogCancellationCompensationApi {
    List<CatalogInventoryMovement> compensateCancellation(UUID orderId, UUID cancellationId);
}
