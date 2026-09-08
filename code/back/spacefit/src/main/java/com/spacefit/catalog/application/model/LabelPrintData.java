package com.spacefit.catalog.application.model;

import java.util.UUID;
import java.math.BigDecimal;

public record LabelPrintData(UUID labelId, String code, String barcode, UUID productId,
		String productName, UUID categoryId, String categoryName, UUID productVariantId,
		String sku, String color, String size, String variantBarcode, BigDecimal effectivePrice) {}
