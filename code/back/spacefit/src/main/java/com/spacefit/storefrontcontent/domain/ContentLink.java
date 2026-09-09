package com.spacefit.storefrontcontent.domain;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ContentLink {

	private static final List<String> DEFAULT_ALLOWED_PATHS = List.of(
			"/", "/products", "/categories", "/cart", "/favorites", "/login");

	private final ContentLinkType type;
	private final UUID targetId;
	private final String internalPath;
	private final String ctaLabel;

	public ContentLink(ContentLinkType type, UUID targetId, String internalPath, String ctaLabel) {
		this(type, targetId, internalPath, ctaLabel, DEFAULT_ALLOWED_PATHS);
	}

	private ContentLink(ContentLinkType type, UUID targetId, String internalPath, String ctaLabel,
			Collection<String> allowedPrefixes) {
		this.type = Objects.requireNonNull(type, "Content link type is required");
		this.targetId = targetId;
		this.internalPath = normalizePath(internalPath);
		this.ctaLabel = TextValues.optional(ctaLabel, 40, "CTA label");
		validateShape();
		if (type == ContentLinkType.INTERNAL_PATH) {
			requireAllowlisted(this.internalPath, allowedPrefixes);
		}
	}

	public static ContentLink none() {
		return new ContentLink(ContentLinkType.NONE, null, null, null);
	}

	public static ContentLink product(UUID productId, String ctaLabel) {
		return new ContentLink(ContentLinkType.PRODUCT, productId, null, ctaLabel);
	}

	public static ContentLink category(UUID categoryId, String ctaLabel) {
		return new ContentLink(ContentLinkType.CATEGORY, categoryId, null, ctaLabel);
	}

	public static ContentLink internalPath(String path, String ctaLabel) {
		return internalPath(path, ctaLabel, DEFAULT_ALLOWED_PATHS);
	}

	public static ContentLink internalPath(String path, String ctaLabel, Collection<String> allowedPrefixes) {
		return new ContentLink(ContentLinkType.INTERNAL_PATH, null, path, ctaLabel, allowedPrefixes);
	}

	public static ContentLink restore(ContentLinkType type, UUID targetId, String internalPath,
			String ctaLabel, Collection<String> allowedPrefixes) {
		return new ContentLink(type, targetId, internalPath, ctaLabel, allowedPrefixes);
	}

	private void validateShape() {
		switch (type) {
			case NONE -> {
				if (targetId != null || internalPath != null || ctaLabel != null) {
					throw new InvalidContentLinkException("A link with type NONE cannot have a target or CTA");
				}
			}
			case PRODUCT, CATEGORY -> {
				if (targetId == null || internalPath != null || ctaLabel == null) {
					throw new InvalidContentLinkException(type + " link requires a target id and CTA label only");
				}
			}
			case INTERNAL_PATH -> {
				if (targetId != null || internalPath == null || ctaLabel == null) {
					throw new InvalidContentLinkException("INTERNAL_PATH link requires a relative path and CTA label only");
				}
			}
		}
	}

	private static String normalizePath(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String normalized;
		try {
			normalized = TextValues.required(value, 512, "Internal path");
		}
		catch (DomainValidationException exception) {
			throw new InvalidContentLinkException("Internal path is unsafe");
		}
		if (!normalized.startsWith("/") || normalized.startsWith("//")
				|| normalized.contains("\\") || normalized.contains(":") || normalized.contains("..")
				|| normalized.contains("<") || normalized.contains(">") || normalized.contains("\"")
				|| normalized.contains("'") || normalized.chars().anyMatch(Character::isISOControl)) {
			throw new InvalidContentLinkException("Internal path is unsafe");
		}
		return normalized;
	}

	private static void requireAllowlisted(String path, Collection<String> allowedPrefixes) {
		if (allowedPrefixes == null || allowedPrefixes.isEmpty()) {
			throw new InvalidContentLinkException("Internal path allowlist is required");
		}
		boolean allowed = allowedPrefixes.stream().filter(Objects::nonNull).map(String::strip)
				.anyMatch(prefix -> "/".equals(prefix) ? "/".equals(path)
						: path.equals(prefix) || path.startsWith(prefix + "/") || path.startsWith(prefix + "?"));
		if (!allowed) {
			throw new InvalidContentLinkException("Internal path is not allowlisted");
		}
	}

	public ContentLinkType type() { return type; }
	public UUID targetId() { return targetId; }
	public String internalPath() { return internalPath; }
	public String ctaLabel() { return ctaLabel; }

	@Override
	public boolean equals(Object candidate) {
		if (this == candidate) return true;
		if (!(candidate instanceof ContentLink other)) return false;
		return type == other.type && Objects.equals(targetId, other.targetId)
				&& Objects.equals(internalPath, other.internalPath)
				&& Objects.equals(ctaLabel, other.ctaLabel);
	}

	@Override
	public int hashCode() {
		return Objects.hash(type, targetId, internalPath, ctaLabel);
	}
}
