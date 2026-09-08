package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.StorefrontVariantView;
import com.spacefit.catalog.application.model.VariantView;

import java.math.BigDecimal;
import java.util.UUID;

public record PublicVariantResponse(UUID id, String sku, String color, String size,
		String barcode, BigDecimal price) {

	static PublicVariantResponse from(VariantView view, BigDecimal productPrice) {
		return new PublicVariantResponse(view.id(), view.sku(), view.color(), view.size(),
				view.barcode(), view.price() == null ? productPrice : view.price());
	}

	static PublicVariantResponse from(StorefrontVariantView view) {
		return new PublicVariantResponse(view.id(), view.sku(), view.color(), view.size(),
				view.barcode(), view.price());
	}
}
