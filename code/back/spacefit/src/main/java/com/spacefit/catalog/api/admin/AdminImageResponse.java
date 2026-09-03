package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.ImageView;

import java.util.UUID;

public record AdminImageResponse(UUID id, UUID productId, String url, int position, boolean primary) {

	static AdminImageResponse from(ImageView view) {
		return new AdminImageResponse(view.id(), view.productId(), view.url(), view.position(), view.primary());
	}
}
