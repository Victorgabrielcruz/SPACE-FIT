package com.spacefit.catalog.domain.label;

import com.spacefit.catalog.domain.DomainValidationException;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public final class Label {

	private final UUID id;
	private final UUID productVariantId;
	private final LabelCode code;
	private final String barcode;
	private boolean active;
	private final Instant createdAt;

	private Label(UUID id, UUID productVariantId, LabelCode code, String barcode,
			boolean active, Instant createdAt) {
		this.id = Objects.requireNonNull(id, "Label id is required");
		this.productVariantId = Objects.requireNonNull(productVariantId, "Label variant id is required");
		this.code = Objects.requireNonNull(code, "Label code is required");
		this.barcode = normalizeBarcode(barcode);
		this.active = active;
		this.createdAt = Objects.requireNonNull(createdAt, "Label creation timestamp is required");
	}

	public static Label create(UUID id, UUID productVariantId, LabelCode code, Instant now) {
		return new Label(id, productVariantId, code, code.value(), true, now);
	}

	public static Label restore(UUID id, UUID productVariantId, LabelCode code, String barcode,
			boolean active, Instant createdAt) {
		return new Label(id, productVariantId, code, barcode, active, createdAt);
	}

	public void activate() { active = true; }
	public void deactivate() { active = false; }

	private static String normalizeBarcode(String value) {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Label barcode is required");
		}
		String normalized = value.strip().toUpperCase(Locale.ROOT);
		if (normalized.length() > 128 || !normalized.matches("[A-Z0-9._-]+")) {
			throw new DomainValidationException("Label barcode is invalid");
		}
		return normalized;
	}

	public UUID id() { return id; }
	public UUID productVariantId() { return productVariantId; }
	public LabelCode code() { return code; }
	public String barcode() { return barcode; }
	public boolean active() { return active; }
	public Instant createdAt() { return createdAt; }
}
