package com.spacefit.catalog.application.model;

import java.util.UUID;

public record StockItemInput(UUID productVariantId, long quantity) {}
