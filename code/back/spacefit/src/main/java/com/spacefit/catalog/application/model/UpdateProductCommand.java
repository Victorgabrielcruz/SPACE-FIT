package com.spacefit.catalog.application.model;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateProductCommand(UUID categoryId, String name, String description, String brand,
		BigDecimal price, BigDecimal promotionalPrice) {}
