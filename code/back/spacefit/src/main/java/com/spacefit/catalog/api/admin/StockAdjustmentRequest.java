package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public record StockAdjustmentRequest(@NotNull UUID requestId, @NotNull Instant expectedUpdatedAt,
		@NotNull UUID productVariantId,
		@PositiveOrZero long targetQuantity,
		@NotBlank @Size(max = 500) String reason) {}
