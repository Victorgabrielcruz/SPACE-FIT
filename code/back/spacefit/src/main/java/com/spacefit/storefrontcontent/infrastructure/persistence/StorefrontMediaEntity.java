package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.domain.media.StorefrontMedia;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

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

	protected StorefrontMediaEntity() {}
	StorefrontMediaEntity(StorefrontMedia media) {
		id = media.id(); storageId = media.storageId(); originalFileName = media.originalFileName();
		contentType = media.contentType(); sizeBytes = media.sizeBytes(); width = media.width();
		height = media.height(); sha256 = media.sha256(); createdAt = media.createdAt(); createdBy = media.createdBy();
	}

	UUID id() { return id; }
	String storageId() { return storageId; }
	String originalFileName() { return originalFileName; }
	String contentType() { return contentType; }
	long sizeBytes() { return sizeBytes; }
	int width() { return width; }
	int height() { return height; }
	String sha256() { return sha256; }
	Instant createdAt() { return createdAt; }
	UUID createdBy() { return createdBy; }
}
