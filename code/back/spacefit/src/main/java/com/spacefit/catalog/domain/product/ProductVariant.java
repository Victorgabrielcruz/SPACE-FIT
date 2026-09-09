package com.spacefit.catalog.domain.product;

import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.MoneyValues;
import com.spacefit.catalog.domain.TextValues;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public final class ProductVariant {

	private final UUID id;
	private final UUID productId;
	private String sku;
	private String color;
	private String size;
	private String barcode;
	private BigDecimal cost;
	private BigDecimal price;
	private boolean primary;
	private boolean active;
	private long version;

	private ProductVariant(UUID id, UUID productId, String sku, String color, String size,
			String barcode, BigDecimal cost, BigDecimal price, boolean primary, boolean active, long version) {
		this.id = Objects.requireNonNull(id, "Variant id is required");
		this.productId = Objects.requireNonNull(productId, "Variant product id is required");
		this.sku = normalizeSku(sku);
		this.color = TextValues.required(color, 80, "Variant color");
		this.size = TextValues.required(size, 40, "Variant size");
		this.barcode = normalizeBarcode(barcode);
		this.cost = MoneyValues.nonNegative(cost, "Variant cost");
		this.price = price == null ? null : MoneyValues.nonNegative(price, "Variant price");
		this.primary = primary;
		this.active = active;
		if (version < 0) {
			throw new DomainValidationException("Variant version cannot be negative");
		}
		this.version = version;
	}

	public static ProductVariant create(UUID id, UUID productId, String sku, String color,
			String size, String barcode, BigDecimal cost, BigDecimal price) {
		return new ProductVariant(id, productId, sku, color, size, barcode, cost, price, false, true, 0);
	}

	public static ProductVariant restore(UUID id, UUID productId, String sku, String color,
			String size, String barcode, BigDecimal cost, BigDecimal price, boolean primary, boolean active, long version) {
		return new ProductVariant(id, productId, sku, color, size, barcode, cost, price, primary, active, version);
	}

	public void update(String sku, String color, String size, String barcode,
			BigDecimal cost, BigDecimal price) {
		String candidateSku = normalizeSku(sku);
		String candidateColor = TextValues.required(color, 80, "Variant color");
		String candidateSize = TextValues.required(size, 40, "Variant size");
		String candidateBarcode = normalizeBarcode(barcode);
		BigDecimal candidateCost = MoneyValues.nonNegative(cost, "Variant cost");
		BigDecimal candidatePrice = price == null ? null : MoneyValues.nonNegative(price, "Variant price");
		this.sku = candidateSku;
		this.color = candidateColor;
		this.size = candidateSize;
		this.barcode = candidateBarcode;
		this.cost = candidateCost;
		this.price = candidatePrice;
	}

	void activate() {
		active = true;
	}

	void deactivate() {
		active = false;
	}

	void markPrimary() { primary = true; }

	void clearPrimary() { primary = false; }

	public static String normalizeSku(String value) {
		String normalized = TextValues.required(value, 64, "Variant SKU")
				.toUpperCase(Locale.ROOT);
		if (!normalized.matches("[A-Z0-9][A-Z0-9._-]*")) {
			throw new DomainValidationException("Variant SKU contains unsupported characters");
		}
		return normalized;
	}

	public static String normalizeBarcode(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String normalized = value.strip().toUpperCase(Locale.ROOT);
		if (normalized.length() > 128 || !normalized.matches("[A-Z0-9._-]+")) {
			throw new DomainValidationException("Variant barcode is invalid");
		}
		return normalized;
	}

	public UUID id() { return id; }
	public UUID productId() { return productId; }
	public String sku() { return sku; }
	public String color() { return color; }
	public String size() { return size; }
	public String barcode() { return barcode; }
	public BigDecimal cost() { return cost; }
	public BigDecimal price() { return price; }
	public boolean primary() { return primary; }
	public boolean active() { return active; }
	public long version() { return version; }
}
