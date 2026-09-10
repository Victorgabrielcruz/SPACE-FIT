package com.spacefit.catalog.application;

import java.util.UUID;

/**
 * Exceção de aplicação lançada pelos serviços do módulo {@code catalog} quando um recurso
 * (categoria, produto, variante, estoque, label ou reserva) não é encontrado pelo
 * identificador ou chave informada.
 */
public final class CatalogResourceNotFoundException extends CatalogApplicationException {

	/**
	 * Cria a exceção indicando o recurso e o identificador (UUID) não encontrado.
	 *
	 * @param resource nome do recurso não encontrado (ex.: "Product", "Variant")
	 * @param id identificador do recurso não encontrado
	 */
	public CatalogResourceNotFoundException(String resource, UUID id) {
		super(resource + " was not found: " + id);
	}

	/**
	 * Cria a exceção indicando o recurso e a chave textual não encontrada.
	 *
	 * @param resource nome do recurso não encontrado (ex.: "Label", "Variant")
	 * @param key chave textual utilizada na busca (ex.: SKU, código de barras ou código de label)
	 */
	public CatalogResourceNotFoundException(String resource, String key) {
		super(resource + " was not found: " + key);
	}
}
