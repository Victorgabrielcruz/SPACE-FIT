package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.stock.StockMovementType;

import java.time.Instant;
import java.util.UUID;

public record MovementSearchCriteria(UUID variantId, StockMovementType type,
		String referenceType, UUID referenceId, Instant from, Instant to) {}
