package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.application.model.CategoryView;

import java.util.UUID;

public record PublicCategoryResponse(UUID id, String name, String description, UUID parentId) {

	static PublicCategoryResponse from(CategoryView view) {
		return new PublicCategoryResponse(view.id(), view.name(), view.description(), view.parentId());
	}
}
