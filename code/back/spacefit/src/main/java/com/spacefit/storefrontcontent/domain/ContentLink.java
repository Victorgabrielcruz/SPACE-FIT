package com.spacefit.storefrontcontent.domain;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Representa {@code ContentLink} e concentra as regras de negócio relacionadas no módulo de conteúdo da vitrine. */
public final class ContentLink {

	private static final List<String> DEFAULT_ALLOWED_PATHS = List.of(
			"/", "/products", "/categories", "/cart", "/favorites", "/login");

	private final ContentLinkType type;
	private final UUID targetId;
	private final String internalPath;
	private final String ctaLabel;

	/** Inicializa {@code ContentLink} e valida as invariantes necessárias. */
	public ContentLink(ContentLinkType type, UUID targetId, String internalPath, String ctaLabel) {
		this(type, targetId, internalPath, ctaLabel, DEFAULT_ALLOWED_PATHS);
	}

	/** Inicializa {@code ContentLink} e valida as invariantes necessárias. */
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

	/** Cria a ausência explícita de vínculo navegável. */
	public static ContentLink none() {
		return new ContentLink(ContentLinkType.NONE, null, null, null);
	}

	/** Cria o valor de domínio correspondente a {@code product}. */
	public static ContentLink product(UUID productId, String ctaLabel) {
		return new ContentLink(ContentLinkType.PRODUCT, productId, null, ctaLabel);
	}

	/** Cria o valor de domínio correspondente a {@code category}. */
	public static ContentLink category(UUID categoryId, String ctaLabel) {
		return new ContentLink(ContentLinkType.CATEGORY, categoryId, null, ctaLabel);
	}

	/** Cria o valor de domínio correspondente a {@code internalPath}. */
	public static ContentLink internalPath(String path, String ctaLabel) {
		return internalPath(path, ctaLabel, DEFAULT_ALLOWED_PATHS);
	}

	/** Cria o valor de domínio correspondente a {@code internalPath}. */
	public static ContentLink internalPath(String path, String ctaLabel, Collection<String> allowedPrefixes) {
		return new ContentLink(ContentLinkType.INTERNAL_PATH, null, path, ctaLabel, allowedPrefixes);
	}

	/** Reconstrói uma instância previamente persistida, reaplicando suas invariantes. */
	public static ContentLink restore(ContentLinkType type, UUID targetId, String internalPath,
			String ctaLabel, Collection<String> allowedPrefixes) {
		return new ContentLink(type, targetId, internalPath, ctaLabel, allowedPrefixes);
	}

	/** Valida as invariantes da operação e rejeita dados inconsistentes. */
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

	/** Normaliza e valida o valor recebido antes de armazená-lo. */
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

	/** Garante a pré-condição necessária para continuar a operação. */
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

	/** Retorna o valor de {@code type}. */
	public ContentLinkType type() { return type; }
	/** Retorna o valor de {@code targetId}. */
	public UUID targetId() { return targetId; }
	/** Cria o valor de domínio correspondente a {@code internalPath}. */
	public String internalPath() { return internalPath; }
	/** Retorna o valor de {@code ctaLabel}. */
	public String ctaLabel() { return ctaLabel; }

	/** Compara ou calcula a identidade por valor deste objeto. */
	@Override
	public boolean equals(Object candidate) {
		if (this == candidate) return true;
		if (!(candidate instanceof ContentLink other)) return false;
		return type == other.type && Objects.equals(targetId, other.targetId)
				&& Objects.equals(internalPath, other.internalPath)
				&& Objects.equals(ctaLabel, other.ctaLabel);
	}

	/** Compara ou calcula a identidade por valor deste objeto. */
	@Override
	public int hashCode() {
		return Objects.hash(type, targetId, internalPath, ctaLabel);
	}
}
