package com.spacefit.catalog.application.port;

import java.util.UUID;

/**
 * Port de saída (outbound) que abstrai o armazenamento binário de imagens de produtos e
 * categorias (ex.: em um bucket S3), implementado por um adapter na camada de infraestrutura.
 */
public interface CatalogImageStorage {

	/**
	 * Armazena o conteúdo binário de uma imagem associada a um produto.
	 *
	 * @param productId identificador do produto ao qual a imagem pertence
	 * @param contentType tipo MIME do conteúdo armazenado
	 * @param content conteúdo binário da imagem
	 * @return referência à imagem armazenada, contendo o identificador de armazenamento e a URL pública
	 */
	StoredImage store(UUID productId, String contentType, byte[] content);

	/**
	 * Lê o conteúdo binário previamente armazenado de uma imagem.
	 *
	 * @param storageId identificador de armazenamento da imagem
	 * @return o tipo de conteúdo e os bytes armazenados da imagem
	 */
	StoredImageContent read(UUID storageId);

	/**
	 * Remove uma imagem previamente armazenada.
	 *
	 * @param image referência da imagem a ser removida do armazenamento
	 */
	void delete(StoredImage image);

	/**
	 * Referência a uma imagem persistida no armazenamento binário.
	 *
	 * @param storageId identificador único da imagem no armazenamento
	 * @param url URL pública de acesso à imagem armazenada
	 */
	record StoredImage(UUID storageId, String url) {}

	/**
	 * Conteúdo binário de uma imagem lida do armazenamento.
	 *
	 * <p>O array {@code content} é defensivamente clonado tanto no construtor compacto quanto no
	 * acessor {@link #content()}, evitando que referências externas mutem o conteúdo armazenado.</p>
	 *
	 * @param contentType tipo MIME do conteúdo da imagem
	 * @param content conteúdo binário bruto da imagem
	 */
	record StoredImageContent(String contentType, byte[] content) {
		/** Cria o conteúdo armazenado preservando os bytes por cópia defensiva. */
		public StoredImageContent {
			content = content.clone();
		}

		/**
		 * Retorna uma cópia defensiva do conteúdo armazenado.
		 *
		 * @return bytes da imagem armazenada
		 */
		@Override
		public byte[] content() {
			return content.clone();
		}
	}
}
