package com.spacefit.catalog.application.model;

import java.util.UUID;

public record LabelPrintData(UUID labelId, String code, String barcode, UUID productId,
		String productName, UUID productVariantId, String sku, String color, String size) {}
