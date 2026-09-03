package com.spacefit.catalog;

import java.time.Instant;
import java.util.UUID;

/** Stock ledger receipt returned to an authorized module operation. */
public record CatalogInventoryMovement(UUID movementId, UUID productVariantId, String type,
		long quantity, long previousQuantity, long newQuantity, long previousReservedQuantity,
		long newReservedQuantity, String referenceType, UUID referenceId, Instant occurredAt) {}
