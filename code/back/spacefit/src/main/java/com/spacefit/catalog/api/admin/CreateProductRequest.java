package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.CreateProductCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CreateProductRequest(
		@NotNull UUID categoryId,
		@NotBlank @Size(max = 180) String name,
		@Size(max = 10_000) String description,
		@Size(max = 120) String brand,
		@NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal price,
		@DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal promotionalPrice,
		@NotEmpty List<@Valid @NotNull CreateVariantRequest> variants) {

	public CreateProductRequest {
		variants = variants == null ? null : List.copyOf(variants);
	}

	CreateProductCommand toCommand() {
		return new CreateProductCommand(categoryId, name, description, brand, price, promotionalPrice,
				variants.stream().map(CreateVariantRequest::toInput).toList());
	}
}
