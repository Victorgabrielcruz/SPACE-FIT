package com.spacefit.catalog;

import java.util.Objects;
import java.util.UUID;

/**
 * Quantidade de uma variante de produto solicitada ao Catalog por outro módulo de negócio
 * (Cart, Order, Sales), usada em cotações, reservas e consumos de estoque.
 *
 * @param productVariantId identificador da variante de produto solicitada
 * @param quantity quantidade solicitada da variante; deve ser positiva
 */
public record CatalogItemRequest(UUID productVariantId, long quantity) {

	/**
	 * Valida a integridade dos componentes do registro antes da construção.
	 *
	 * @throws NullPointerException se o identificador da variante for nulo
	 * @throws IllegalArgumentException se a quantidade não for positiva
	 */
	public CatalogItemRequest {
		Objects.requireNonNull(productVariantId, "Catalog item variant id is required");
		if (quantity <= 0) {
			throw new IllegalArgumentException("Catalog item quantity must be positive");
		}
	}
}
