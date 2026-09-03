package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record ReorderImagesRequest(@NotEmpty List<@NotNull UUID> imageIds) {

	public ReorderImagesRequest {
		imageIds = imageIds == null ? null : List.copyOf(imageIds);
	}
}
