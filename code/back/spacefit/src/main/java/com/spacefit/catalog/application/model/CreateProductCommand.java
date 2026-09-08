package com.spacefit.catalog.application.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CreateProductCommand(UUID categoryId, String name, String description, String brand,
		BigDecimal price, BigDecimal promotionalPrice, List<String> tags, List<VariantInput> variants) {

	public CreateProductCommand(UUID categoryId, String name, String description, String brand,
			BigDecimal price, BigDecimal promotionalPrice, List<VariantInput> variants) {
		this(categoryId, name, description, brand, price, promotionalPrice, List.of(), variants);
	}

	public CreateProductCommand {
		variants = variants == null ? null : List.copyOf(variants);
		tags = tags == null ? List.of() : List.copyOf(tags);
	}
}
