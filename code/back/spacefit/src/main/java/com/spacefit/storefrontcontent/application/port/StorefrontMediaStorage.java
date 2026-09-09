package com.spacefit.storefrontcontent.application.port;

import java.util.UUID;

public interface StorefrontMediaStorage {

	StoredMedia store(UUID mediaId, String originalFileName, String contentType, byte[] content);

	StoredMediaContent read(String storageId);

	void delete(String storageId);

	record StoredMedia(String storageId, String contentType, long sizeBytes, int width,
			int height, String sha256) {}

	record StoredMediaContent(String contentType, byte[] content) {
		public StoredMediaContent {
			content = content.clone();
		}

		@Override
		public byte[] content() {
			return content.clone();
		}
	}
}
