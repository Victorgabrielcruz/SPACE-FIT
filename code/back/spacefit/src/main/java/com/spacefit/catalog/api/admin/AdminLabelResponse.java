package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.LabelView;

import java.time.Instant;
import java.util.UUID;

public record AdminLabelResponse(UUID id, UUID productVariantId, String code, String barcode,
		boolean active, Instant createdAt) {

	static AdminLabelResponse from(LabelView view) {
		return new AdminLabelResponse(view.id(), view.productVariantId(), view.code(), view.barcode(),
				view.active(), view.createdAt());
	}
}
