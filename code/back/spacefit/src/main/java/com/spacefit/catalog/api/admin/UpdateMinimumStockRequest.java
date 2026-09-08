package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record UpdateMinimumStockRequest(@PositiveOrZero long minimumStock,
		@NotNull Instant expectedUpdatedAt) {}
