package com.spacefit.catalog.application;

/**
 * Exceção de aplicação lançada quando um valor de catálogo que deve ser único (ex.: SKU ou
 * código de barras de uma variante) já está registrado em outro produto/variante.
 */
public final class DuplicateCatalogValueException extends CatalogApplicationException {

	/**
	 * Cria a exceção indicando o campo cujo valor já está cadastrado.
	 *
	 * @param field nome do campo duplicado (ex.: "SKU", "barcode")
	 */
	public DuplicateCatalogValueException(String field) {
		super("Catalog " + field + " is already registered");
	}
}
