package com.spacefit.catalog.domain.product;

import com.spacefit.catalog.domain.DomainValidationException;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public final class ProductImage {

	private final UUID id;
	private final UUID productId;
	private String url;
	private int position;
	private boolean primary;

	private ProductImage(UUID id, UUID productId, String url, int position, boolean primary) {
		this.id = Objects.requireNonNull(id, "Image id is required");
		this.productId = Objects.requireNonNull(productId, "Image product id is required");
		this.url = normalizeUrl(url);
		if (position < 0) {
			throw new DomainValidationException("Image position cannot be negative");
		}
		this.position = position;
		this.primary = primary;
	}

	public static ProductImage create(UUID id, UUID productId, String url, int position) {
		return new ProductImage(id, productId, url, position, false);
	}

	public static ProductImage restore(UUID id, UUID productId, String url, int position, boolean primary) {
		return new ProductImage(id, productId, url, position, primary);
	}

	public void updateUrl(String url) {
		this.url = normalizeUrl(url);
	}

	void setPosition(int position) {
		if (position < 0) {
			throw new DomainValidationException("Image position cannot be negative");
		}
		this.position = position;
	}

	void markPrimary() { primary = true; }
	void clearPrimary() { primary = false; }

	private static String normalizeUrl(String value) {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Image URL is required");
		}
		String normalized = value.strip();
		if (normalized.length() > 2048) {
			throw new DomainValidationException("Image URL cannot exceed 2048 characters");
		}
		try {
			URI uri = new URI(normalized);
			String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
			if (!("http".equals(scheme) || "https".equals(scheme)) || uri.getHost() == null) {
				throw new DomainValidationException("Image URL must use HTTP or HTTPS");
			}
			return uri.toASCIIString();
		} catch (URISyntaxException exception) {
			throw new DomainValidationException("Image URL is invalid");
		}
	}

	public UUID id() { return id; }
	public UUID productId() { return productId; }
	public String url() { return url; }
	public int position() { return position; }
	public boolean primary() { return primary; }
}
