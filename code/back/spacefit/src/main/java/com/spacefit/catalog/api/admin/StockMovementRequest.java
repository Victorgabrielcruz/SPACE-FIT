package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.domain.stock.StockMovementType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record StockMovementRequest(
		@NotNull UUID productVariantId,
		@NotNull StockMovementType type,
		@Positive long quantity,
		@Size(max = 80) String referenceType,
		UUID referenceId,
		@Size(max = 500) String reason) {}
