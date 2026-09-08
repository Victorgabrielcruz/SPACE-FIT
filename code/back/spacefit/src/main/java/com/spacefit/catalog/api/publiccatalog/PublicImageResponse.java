package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.StorefrontImageView;
import com.spacefit.catalog.application.model.ImageView;

import java.util.UUID;

public record PublicImageResponse(UUID id, String url, int position, boolean primary) {

	static PublicImageResponse from(ImageView view) {
		return new PublicImageResponse(view.id(), view.url(), view.position(), view.primary());
	}

	static PublicImageResponse from(StorefrontImageView view) {
		return new PublicImageResponse(view.id(), view.url(), view.position(), view.primary());
	}
}
