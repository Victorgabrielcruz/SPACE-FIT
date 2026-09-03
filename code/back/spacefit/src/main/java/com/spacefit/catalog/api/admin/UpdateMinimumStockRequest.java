package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.PositiveOrZero;

public record UpdateMinimumStockRequest(@PositiveOrZero long minimumStock) {}
