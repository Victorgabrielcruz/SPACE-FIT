package com.spacefit.catalog.application;

/**
 * Exceção de aplicação lançada quando a comunicação com o armazenamento externo de imagens
 * (ex.: S3) falha durante o upload/leitura/remoção de imagens de categorias ou produtos.
 */
public final class CatalogImageStorageException extends CatalogApplicationException {

	/**
	 * Cria a exceção encapsulando a causa raiz da falha de armazenamento.
	 *
	 * @param message mensagem descritiva do erro de armazenamento
	 * @param cause causa original propagada pelo provedor de armazenamento
	 */
	public CatalogImageStorageException(String message, Throwable cause) {
		super(message);
		initCause(cause);
	}
}
