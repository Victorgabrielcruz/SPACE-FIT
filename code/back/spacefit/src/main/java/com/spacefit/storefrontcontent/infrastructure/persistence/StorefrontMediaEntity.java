package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.domain.media.StorefrontMedia;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Representa a entidade JPA interna {@code StorefrontMediaEntity}; não deve atravessar a fronteira da infraestrutura. */
@Entity
@Table(name = "storefront_media", schema = "storefront_content")
class StorefrontMediaEntity {

	@Id private UUID id;
	@Column(name = "storage_id", nullable = false, unique = true, length = 255) private String storageId;
	@Column(name = "original_file_name", nullable = false, length = 255) private String originalFileName;
	@Column(name = "content_type", nullable = false, length = 32) private String contentType;
	@Column(name = "size_bytes", nullable = false) private long sizeBytes;
	@Column(nullable = false) private int width;
	@Column(nullable = false) private int height;
	@Column(length = 64) private String sha256;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	@Column(name = "created_by", nullable = false, updatable = false) private UUID createdBy;

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	protected StorefrontMediaEntity() {}
	/** Inicializa o adapter com as dependências técnicas necessárias. */
	StorefrontMediaEntity(StorefrontMedia media) {
		id = media.id(); storageId = media.storageId(); originalFileName = media.originalFileName();
		contentType = media.contentType(); sizeBytes = media.sizeBytes(); width = media.width();
		height = media.height(); sha256 = media.sha256(); createdAt = media.createdAt(); createdBy = media.createdBy();
	}

	/** Retorna o valor persistido de {@code id}. */
	UUID id() { return id; }
	/** Retorna o valor persistido de {@code storageId}. */
	String storageId() { return storageId; }
	/** Retorna o valor persistido de {@code originalFileName}. */
	String originalFileName() { return originalFileName; }
	/** Retorna o valor persistido de {@code contentType}. */
	String contentType() { return contentType; }
	/** Retorna o valor persistido de {@code sizeBytes}. */
	long sizeBytes() { return sizeBytes; }
	/** Retorna o valor persistido de {@code width}. */
	int width() { return width; }
	/** Retorna o valor persistido de {@code height}. */
	int height() { return height; }
	/** Retorna o valor persistido de {@code sha256}. */
	String sha256() { return sha256; }
	/** Retorna o valor persistido de {@code createdAt}. */
	Instant createdAt() { return createdAt; }
	/** Retorna o valor persistido de {@code createdBy}. */
	UUID createdBy() { return createdBy; }
}
