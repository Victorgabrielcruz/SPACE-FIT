package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.product.ProductImage;

import java.util.UUID;

public record ImageView(UUID id, UUID productId, String url, int position, boolean primary) {

	public static ImageView from(ProductImage image) {
		return new ImageView(image.id(), image.productId(), image.url(), image.position(), image.primary());
	}
}
