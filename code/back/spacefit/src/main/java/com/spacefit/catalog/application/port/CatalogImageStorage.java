package com.spacefit.catalog.application.port;

import java.util.UUID;

public interface CatalogImageStorage {

	StoredImage store(UUID productId, String contentType, byte[] content);

	StoredImageContent read(UUID storageId);

	void delete(StoredImage image);

	record StoredImage(UUID storageId, String url) {}

	record StoredImageContent(String contentType, byte[] content) {
		public StoredImageContent {
			content = content.clone();
		}

		@Override
		public byte[] content() {
			return content.clone();
		}
	}
}
