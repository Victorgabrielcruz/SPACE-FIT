package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.application.model.CategoryTreeView;

import java.util.List;
import java.util.UUID;

public record PublicCategoryTreeResponse(UUID id, String name, List<PublicCategoryTreeResponse> children) {

	public PublicCategoryTreeResponse {
		children = List.copyOf(children);
	}

	static PublicCategoryTreeResponse from(CategoryTreeView view) {
		return new PublicCategoryTreeResponse(view.id(), view.name(),
				view.children().stream().map(PublicCategoryTreeResponse::from).toList());
	}
}
