package com.spacefit.catalog.domain.product;

import com.spacefit.catalog.domain.CatalogConflictException;

/**
 * Exceção lançada quando uma variante de produto viola uma regra de
 * consistência, como duplicidade de SKU/código de barras, ausência de variante
 * ativa/primária, ou tentativa de remover a última variante do produto.
 */
public final class ProductVariantConflictException extends CatalogConflictException {

	/**
	 * Cria a exceção de conflito de variante com a mensagem descritiva do problema.
	 *
	 * @param message descrição do conflito de variante detectado
	 */
	public ProductVariantConflictException(String message) {
		super(message);
	}
}
