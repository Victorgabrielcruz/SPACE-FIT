package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.UpdateProductCommand;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;

public record UpdateProductRequest(
		@NotNull UUID categoryId,
		@NotBlank @Size(max = 180) String name,
		@Size(max = 10_000) String description,
		@Size(max = 120) String brand,
		@NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal price,
		@DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal promotionalPrice,
		@Size(max = 20) List<@NotBlank @Size(max = 50) String> tags) {

	public UpdateProductRequest(UUID categoryId, String name, String description, String brand,
			BigDecimal price, BigDecimal promotionalPrice) {
		this(categoryId, name, description, brand, price, promotionalPrice, List.of());
	}

	public UpdateProductRequest {
		tags = tags == null ? List.of() : List.copyOf(tags);
	}

	UpdateProductCommand toCommand() {
		return new UpdateProductCommand(categoryId, name, description, brand, price, promotionalPrice, tags);
	}
}
