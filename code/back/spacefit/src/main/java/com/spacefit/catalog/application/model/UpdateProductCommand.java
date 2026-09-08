package com.spacefit.catalog.application.model;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;

public record UpdateProductCommand(UUID categoryId, String name, String description, String brand,
		BigDecimal price, BigDecimal promotionalPrice, List<String> tags) {

	public UpdateProductCommand(UUID categoryId, String name, String description, String brand,
			BigDecimal price, BigDecimal promotionalPrice) {
		this(categoryId, name, description, brand, price, promotionalPrice, List.of());
	}

	public UpdateProductCommand {
		tags = tags == null ? List.of() : List.copyOf(tags);
	}
}
