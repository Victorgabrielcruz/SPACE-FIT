package com.spacefit.catalog;

/**
 * Exceção de tempo de execução lançada no boundary público do Catalog quando um item (produto
 * ou variante) solicitado por outro módulo não pode ser localizado ou cotado, encerrando a
 * operação de forma explícita para o módulo consumidor.
 */
public final class CatalogItemNotFoundException extends RuntimeException {

	/**
	 * Cria a exceção com a mensagem descrevendo o item de catálogo não encontrado.
	 *
	 * @param message descrição do item ou identificador que não pôde ser localizado no catálogo
	 */
	public CatalogItemNotFoundException(String message) {
		super(message);
	}
}
