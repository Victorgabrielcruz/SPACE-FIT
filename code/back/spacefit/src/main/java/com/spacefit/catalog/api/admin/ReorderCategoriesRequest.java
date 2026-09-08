package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record ReorderCategoriesRequest(UUID parentId,
		@NotEmpty List<@NotNull UUID> orderedCategoryIds) {
	public ReorderCategoriesRequest {
		orderedCategoryIds = orderedCategoryIds == null ? null : List.copyOf(orderedCategoryIds);
	}
}
