package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.category.Category;

import java.time.Instant;
import java.util.UUID;

public record CategoryView(UUID id, String name, String description, UUID parentId,
		boolean active, boolean publiclyVisible, Instant createdAt, Instant updatedAt) {

	public static CategoryView from(Category category) {
		return new CategoryView(category.id(), category.name(), category.description(), category.parentId(),
				category.active(), category.publiclyVisible(), category.createdAt(), category.updatedAt());
	}
}
