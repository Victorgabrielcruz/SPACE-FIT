package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.product.Product;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ProductView(UUID id, UUID categoryId, String name, String description, String brand,
		BigDecimal price, BigDecimal promotionalPrice, List<String> tags, boolean active, boolean featured,
		Instant createdAt, Instant updatedAt, long version, List<VariantView> variants,
		List<ImageView> images) {

	public ProductView(UUID id, UUID categoryId, String name, String description, String brand,
			BigDecimal price, BigDecimal promotionalPrice, boolean active, boolean featured,
			Instant createdAt, Instant updatedAt, long version, List<VariantView> variants,
			List<ImageView> images) {
		this(id, categoryId, name, description, brand, price, promotionalPrice, List.of(), active,
				featured, createdAt, updatedAt, version, variants, images);
	}

	public ProductView {
		variants = List.copyOf(variants);
		images = List.copyOf(images);
		tags = List.copyOf(tags);
	}

	public static ProductView from(Product product) {
		return new ProductView(product.id(), product.categoryId(), product.name(), product.description(),
				product.brand(), product.price(), product.promotionalPrice(), product.tags().stream().sorted().toList(), product.active(),
				product.featured(), product.createdAt(), product.updatedAt(), product.version(),
				product.variants().stream().map(VariantView::from).toList(),
				product.images().stream().map(ImageView::from).toList());
	}
}
