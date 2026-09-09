package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.VariantView;

import java.math.BigDecimal;
import java.util.UUID;

public record AdminVariantResponse(UUID id, UUID productId, String sku, String color, String size,
		String barcode, BigDecimal cost, BigDecimal price, boolean primary, boolean active, long version) {

	static AdminVariantResponse from(VariantView view) {
		return new AdminVariantResponse(view.id(), view.productId(), view.sku(), view.color(), view.size(),
				view.barcode(), view.cost(), view.price(), view.primary(), view.active(), view.version());
	}
}
