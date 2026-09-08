package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.ProductView;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AdminProductResponse(UUID id, UUID categoryId, String name, String description, String brand,
		BigDecimal price, BigDecimal promotionalPrice, List<String> tags, boolean active, boolean featured,
		Instant createdAt, Instant updatedAt, long version, List<AdminVariantResponse> variants,
		List<AdminImageResponse> images) {

	public AdminProductResponse {
		variants = List.copyOf(variants);
		images = List.copyOf(images);
		tags = List.copyOf(tags);
	}

	static AdminProductResponse from(ProductView view) {
		return new AdminProductResponse(view.id(), view.categoryId(), view.name(), view.description(), view.brand(),
				view.price(), view.promotionalPrice(), view.tags(), view.active(), view.featured(), view.createdAt(), view.updatedAt(),
				view.version(), view.variants().stream().map(AdminVariantResponse::from).toList(),
				view.images().stream().map(AdminImageResponse::from).toList());
	}
}
