package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.LabelPrintData;

import java.util.UUID;

public record LabelPrintDataResponse(UUID labelId, String code, String barcode, UUID productId,
		String productName, UUID productVariantId, String sku, String color, String size) {

	static LabelPrintDataResponse from(LabelPrintData data) {
		return new LabelPrintDataResponse(data.labelId(), data.code(), data.barcode(), data.productId(),
				data.productName(), data.productVariantId(), data.sku(), data.color(), data.size());
	}
}
