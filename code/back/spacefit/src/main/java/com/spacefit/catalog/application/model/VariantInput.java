package com.spacefit.catalog.application.model;

import java.math.BigDecimal;

public record VariantInput(String sku, String color, String size, String barcode,
		BigDecimal cost, BigDecimal price) {}
