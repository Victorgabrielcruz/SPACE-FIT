package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.VariantInput;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdateVariantRequest(
		@NotBlank @Size(max = 64) @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9._-]*") String sku,
		@NotBlank @Size(max = 80) String color,
		@NotBlank @Size(max = 40) String size,
		@Size(max = 128) @Pattern(regexp = "[A-Za-z0-9._-]*") String barcode,
		@NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal cost,
		@DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal price) {

	VariantInput toInput() {
		return new VariantInput(sku, color, size, barcode, cost, price);
	}
}
