package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.product.ProductVariant;

import java.math.BigDecimal;
import java.util.UUID;

public record VariantView(UUID id, UUID productId, String sku, String color, String size,
		String barcode, BigDecimal cost, BigDecimal price, boolean primary, boolean active, long version) {

	public static VariantView from(ProductVariant variant) {
		return new VariantView(variant.id(), variant.productId(), variant.sku(), variant.color(),
				variant.size(), variant.barcode(), variant.cost(), variant.price(), variant.primary(),
				variant.active(), variant.version());
	}
}
