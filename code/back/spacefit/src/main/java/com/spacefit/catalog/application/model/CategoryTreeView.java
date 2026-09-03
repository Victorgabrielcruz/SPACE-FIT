package com.spacefit.catalog.application.model;

import java.util.List;
import java.util.UUID;

public record CategoryTreeView(UUID id, String name, boolean active, List<CategoryTreeView> children) {

	public CategoryTreeView {
		children = List.copyOf(children);
	}
}
