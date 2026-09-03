package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.CategoryTreeView;

import java.util.List;
import java.util.UUID;

public record AdminCategoryTreeResponse(UUID id, String name, boolean active,
		List<AdminCategoryTreeResponse> children) {

	public AdminCategoryTreeResponse {
		children = List.copyOf(children);
	}

	static AdminCategoryTreeResponse from(CategoryTreeView view) {
		return new AdminCategoryTreeResponse(view.id(), view.name(), view.active(),
				view.children().stream().map(AdminCategoryTreeResponse::from).toList());
	}
}
