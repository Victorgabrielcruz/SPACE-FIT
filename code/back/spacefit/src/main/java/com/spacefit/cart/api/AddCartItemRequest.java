package com.spacefit.cart.api;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Corpo HTTP para adicionar unidades de uma variante ao carrinho.
 *
 * @param productVariantId variante a adicionar
 * @param quantity quantidade incremental positiva
 */
public record AddCartItemRequest(
		@NotNull UUID productVariantId,
		@Min(1) int quantity) {

	/**
	 * Rejeita propriedades JSON não previstas no contrato.
	 *
	 * @param field nome da propriedade desconhecida
	 * @param value valor recebido
	 */
	@JsonAnySetter
	public void rejectUnknownField(String field, Object value) {
		throw new IllegalArgumentException("Unknown cart item field: " + field);
	}
}
