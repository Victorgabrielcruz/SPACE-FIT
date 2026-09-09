package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.CategoryView;

import java.time.Instant;
import java.util.UUID;

public record AdminCategoryResponse(UUID id, String name, String description, String imageUrl,
		String imageAlt, UUID parentId,
		int position, String publicPath, long productCount, long activeProductCount,
		boolean active, boolean publiclyVisible, Instant createdAt, Instant updatedAt) {

	static AdminCategoryResponse from(CategoryView view) {
		return new AdminCategoryResponse(view.id(), view.name(), view.description(), view.imageUrl(),
				view.imageAlt(), view.parentId(),
				view.position(), view.publicPath(), view.productCount(), view.activeProductCount(),
				view.active(), view.publiclyVisible(), view.createdAt(), view.updatedAt());
	}
}
