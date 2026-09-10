package com.spacefit.cart.api;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.Min;

/**
 * Corpo HTTP para substituir a quantidade de um item.
 *
 * @param quantity nova quantidade positiva
 */
public record UpdateCartItemRequest(@Min(1) int quantity) {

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
