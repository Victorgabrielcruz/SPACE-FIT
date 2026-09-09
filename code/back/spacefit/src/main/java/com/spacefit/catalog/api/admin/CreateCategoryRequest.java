package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.CategoryInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateCategoryRequest(
		@NotBlank @Size(max = 120) String name,
		@Size(max = 500) String description,
		@Size(max = 2048) String imageUrl,
		@Size(max = 180) String imageAlt,
		UUID parentId) {

	CategoryInput toInput() {
		return new CategoryInput(name, description, imageUrl, imageAlt, parentId);
	}
}
