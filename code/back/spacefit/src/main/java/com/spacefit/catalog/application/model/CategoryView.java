package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.category.Category;

import java.time.Instant;
import java.text.Normalizer;
import java.util.Locale;
import java.util.UUID;

public record CategoryView(UUID id, String name, String description, String imageUrl, String imageAlt, UUID parentId,
		int position, String publicPath, long productCount, long activeProductCount,
		boolean active, boolean publiclyVisible, Instant createdAt, Instant updatedAt) {

	public CategoryView(UUID id, String name, String description, UUID parentId,
			boolean active, boolean publiclyVisible, Instant createdAt, Instant updatedAt) {
		this(id, name, description, null, null, parentId, 0, null, 0, 0,
				active, publiclyVisible, createdAt, updatedAt);
	}

	public static CategoryView from(Category category) {
		return from(category, CategoryProductCount.ZERO);
	}

	public static CategoryView from(Category category, CategoryProductCount products) {
		return new CategoryView(category.id(), category.name(), category.description(),
				category.imageUrl(), category.imageAlt(), category.parentId(),
				category.position(), publicPath(category), products.total(), products.active(), category.active(),
				category.publiclyVisible(), category.createdAt(), category.updatedAt());
	}

	private static String publicPath(Category category) {
		String current = slug(category.name(), category.id());
		return category.parent() == null ? "/categoria/" + current
				: publicPath(category.parent()) + "/" + current;
	}

	private static String slug(String value, UUID fallback) {
		String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
				.replaceAll("\\p{M}+", "")
				.toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9]+", "-")
				.replaceAll("(^-|-$)", "");
		return normalized.isBlank() ? fallback.toString() : normalized;
	}
}
