package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.label.Label;

import java.time.Instant;
import java.util.UUID;

public record LabelView(UUID id, UUID productVariantId, String code, String barcode,
		boolean active, Instant createdAt) {

	public static LabelView from(Label label) {
		return new LabelView(label.id(), label.productVariantId(), label.code().value(),
				label.barcode(), label.active(), label.createdAt());
	}
}
