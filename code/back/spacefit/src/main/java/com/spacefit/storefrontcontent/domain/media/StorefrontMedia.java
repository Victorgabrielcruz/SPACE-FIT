package com.spacefit.storefrontcontent.domain.media;

import com.spacefit.storefrontcontent.domain.DomainValidationException;
import com.spacefit.storefrontcontent.domain.TextValues;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/** Representa {@code StorefrontMedia} e concentra as regras de negócio relacionadas no módulo de conteúdo da vitrine. */
public final class StorefrontMedia {

	private final UUID id;
	private final String storageId;
	private final String originalFileName;
	private final String contentType;
	private final long sizeBytes;
	private final int width;
	private final int height;
	private final String sha256;
	private final Instant createdAt;
	private final UUID createdBy;

	/** Inicializa {@code StorefrontMedia} e valida as invariantes necessárias. */
	private StorefrontMedia(UUID id, String storageId, String originalFileName, String contentType,
			long sizeBytes, int width, int height, String sha256, Instant createdAt, UUID createdBy) {
		this.id = Objects.requireNonNull(id, "Storefront media id is required");
		this.storageId = normalizeStorageId(storageId);
		this.originalFileName = normalizeFileName(originalFileName);
		this.contentType = normalizeContentType(contentType);
		if (sizeBytes <= 0) {
			throw new DomainValidationException("Storefront media size must be positive");
		}
		if (width <= 0 || height <= 0) {
			throw new DomainValidationException("Storefront media dimensions must be positive");
		}
		this.sizeBytes = sizeBytes;
		this.width = width;
		this.height = height;
		this.sha256 = normalizeSha256(sha256);
		this.createdAt = Objects.requireNonNull(createdAt, "Storefront media creation timestamp is required");
		this.createdBy = Objects.requireNonNull(createdBy, "Storefront media actor id is required");
	}

	/** Cria uma nova instância válida para iniciar seu ciclo de vida. */
	public static StorefrontMedia create(UUID id, String storageId, String originalFileName,
			String contentType, long sizeBytes, int width, int height, String sha256,
			Instant now, UUID actorId) {
		return new StorefrontMedia(id, storageId, originalFileName, contentType, sizeBytes,
				width, height, sha256, now, actorId);
	}

	/** Reconstrói uma instância previamente persistida, reaplicando suas invariantes. */
	public static StorefrontMedia restore(UUID id, String storageId, String originalFileName,
			String contentType, long sizeBytes, int width, int height, String sha256,
			Instant createdAt, UUID createdBy) {
		return new StorefrontMedia(id, storageId, originalFileName, contentType, sizeBytes,
				width, height, sha256, createdAt, createdBy);
	}

	/** Garante a pré-condição necessária para continuar a operação. */
	public void requireRemovable(boolean referenced) {
		if (referenced) {
			throw new StorefrontMediaInUseException();
		}
	}

	/** Normaliza e valida o valor recebido antes de armazená-lo. */
	private static String normalizeStorageId(String value) {
		String normalized = TextValues.required(value, 255, "Storefront media storage id");
		if (!normalized.matches("[A-Za-z0-9][A-Za-z0-9._-]*")) {
			throw new DomainValidationException("Storefront media storage id must be opaque");
		}
		return normalized;
	}

	/** Normaliza e valida o valor recebido antes de armazená-lo. */
	private static String normalizeFileName(String value) {
		String normalized = TextValues.required(value, 255, "Storefront media original file name");
		if (normalized.contains("/") || normalized.contains("\\")
				|| normalized.chars().anyMatch(Character::isISOControl)) {
			throw new DomainValidationException("Storefront media original file name is unsafe");
		}
		return normalized;
	}

	/** Normaliza e valida o valor recebido antes de armazená-lo. */
	private static String normalizeContentType(String value) {
		String normalized = TextValues.required(value, 32, "Storefront media content type")
				.toLowerCase(Locale.ROOT);
		if (!"image/jpeg".equals(normalized) && !"image/png".equals(normalized)) {
			throw new DomainValidationException("Only JPEG and PNG storefront media are supported");
		}
		return normalized;
	}

	/** Normaliza e valida o valor recebido antes de armazená-lo. */
	private static String normalizeSha256(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String normalized = value.strip().toLowerCase(Locale.ROOT);
		if (!normalized.matches("[a-f0-9]{64}")) {
			throw new DomainValidationException("Storefront media SHA-256 is invalid");
		}
		return normalized;
	}

	/** Retorna o valor de {@code id}. */
	public UUID id() { return id; }
	/** Retorna o valor de {@code storageId}. */
	public String storageId() { return storageId; }
	/** Retorna o valor de {@code originalFileName}. */
	public String originalFileName() { return originalFileName; }
	/** Retorna o valor de {@code contentType}. */
	public String contentType() { return contentType; }
	/** Retorna o valor de {@code sizeBytes}. */
	public long sizeBytes() { return sizeBytes; }
	/** Retorna o valor de {@code width}. */
	public int width() { return width; }
	/** Retorna o valor de {@code height}. */
	public int height() { return height; }
	/** Retorna o valor de {@code sha256}. */
	public String sha256() { return sha256; }
	/** Retorna o instante de criação. */
	public Instant createdAt() { return createdAt; }
	/** Cria uma nova instância válida para iniciar seu ciclo de vida. */
	public UUID createdBy() { return createdBy; }
}
