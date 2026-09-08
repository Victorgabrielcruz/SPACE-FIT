package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.StorefrontProductView;
import com.spacefit.catalog.application.model.ProductView;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record PublicProductResponse(UUID id, UUID categoryId, String name, String description,
		String brand, BigDecimal price, BigDecimal promotionalPrice, boolean featured,
		List<String> tags, List<PublicVariantResponse> variants, List<PublicImageResponse> images) {

	public PublicProductResponse {
		variants = List.copyOf(variants);
		images = List.copyOf(images);
		tags = List.copyOf(tags);
	}

	static PublicProductResponse from(ProductView view) {
		BigDecimal effectiveProductPrice = view.promotionalPrice() == null ? view.price() : view.promotionalPrice();
		return new PublicProductResponse(view.id(), view.categoryId(), view.name(), view.description(), view.brand(),
				view.price(), view.promotionalPrice(), view.featured(), view.tags(),
				view.variants().stream().filter(variant -> variant.active())
						.map(variant -> PublicVariantResponse.from(variant, effectiveProductPrice)).toList(),
				view.images().stream().map(PublicImageResponse::from).toList());
	}

	static PublicProductResponse from(StorefrontProductView view) {
		return new PublicProductResponse(view.id(), view.categoryId(), view.name(), view.description(), view.brand(),
				view.price(), view.promotionalPrice(), view.featured(), view.tags(),
				view.variants().stream().map(PublicVariantResponse::from).toList(),
				view.images().stream().map(PublicImageResponse::from).toList());
	}
}
