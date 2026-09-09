package com.spacefit.catalog.application.model;

import java.util.UUID;

public record CategoryInput(String name, String description, String imageUrl, String imageAlt,
		UUID parentId) {

	public CategoryInput(String name, String description, UUID parentId) {
		this(name, description, null, null, parentId);
	}
}
