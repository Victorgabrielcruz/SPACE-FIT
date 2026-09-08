package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.LabelPrintData;

import java.util.UUID;
import java.math.BigDecimal;

public record LabelPrintDataResponse(UUID labelId, String code, String barcode, UUID productId,
		String productName, UUID categoryId, String categoryName, UUID productVariantId,
		String sku, String color, String size, String variantBarcode, BigDecimal effectivePrice) {

	static LabelPrintDataResponse from(LabelPrintData data) {
		return new LabelPrintDataResponse(data.labelId(), data.code(), data.barcode(), data.productId(),
				data.productName(), data.categoryId(), data.categoryName(), data.productVariantId(), data.sku(),
				data.color(), data.size(), data.variantBarcode(), data.effectivePrice());
	}
}
