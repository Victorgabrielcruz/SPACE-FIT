package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.CategoryInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UpdateCategoryRequest(
		@NotBlank @Size(max = 120) String name,
		@Size(max = 500) String description,
		UUID parentId) {

	CategoryInput toInput() {
		return new CategoryInput(name, description, parentId);
	}
}
