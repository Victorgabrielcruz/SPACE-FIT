package com.spacefit.storefrontcontent.application.port;

import java.util.UUID;

/** Define o contrato de aplicação {@code StorefrontMediaStorage}. */
public interface StorefrontMediaStorage {

	/** Armazena o conteúdo binário validado e retorna seus metadados. */
	StoredMedia store(UUID mediaId, String originalFileName, String contentType, byte[] content);

	/** Lê o binário e combina seu hash com os metadados persistidos. */
	StoredMediaContent read(String storageId);

	/** Remove o agregado informado da persistência. */
	void delete(String storageId);

	/** Transporta, de forma imutável, os dados de {@code StoredMedia} entre a API e a aplicação. */
	record StoredMedia(String storageId, String contentType, long sizeBytes, int width,
			int height, String sha256) {}

	/** Transporta, de forma imutável, os dados de {@code StoredMediaContent} entre a API e a aplicação. */
	record StoredMediaContent(String contentType, byte[] content, String sha256) {
		/** Cria conteúdo armazenado sem hash conhecido, preservando a cópia defensiva dos bytes. */
		public StoredMediaContent(String contentType, byte[] content) {
			this(contentType, content, null);
		}

		/** Valida os metadados e protege os bytes armazenados por cópia defensiva. */
		public StoredMediaContent {
			content = content.clone();
		}

		/** Retorna uma cópia defensiva dos bytes armazenados. */
		@Override
		public byte[] content() {
			return content.clone();
		}

		/** Retorna o ETag forte associado ao conteúdo armazenado. */
		public String etag() {
			return sha256 == null ? null : "\"" + sha256 + "\"";
		}
	}
}
