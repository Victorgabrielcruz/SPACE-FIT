package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.DomainValidationException;

/**
 * Objeto de valor que representa uma quantidade válida de uma variante no carrinho.
 *
 * @param value quantidade atual, sempre positiva
 * @param limit maior quantidade permitida para um item
 */
public record CartQuantity(int value, int limit) {

	/** Valida os componentes e garante que {@code 1 <= value <= limit}. */
	public CartQuantity {
		if (limit <= 0) {
			throw new DomainValidationException("Cart quantity limit must be positive");
		}
		if (value <= 0) {
			throw new InvalidCartQuantityException("Cart quantity must be positive");
		}
		if (value > limit) {
			throw new InvalidCartQuantityException("Cart quantity cannot exceed " + limit);
		}
	}

	/**
	 * Cria uma quantidade validada.
	 *
	 * @param value quantidade desejada
	 * @param limit limite configurado
	 * @return quantidade válida
	 * @throws DomainValidationException se o limite não for positivo
	 * @throws InvalidCartQuantityException se o valor estiver fora do intervalo permitido
	 */
	public static CartQuantity of(int value, int limit) {
		return new CartQuantity(value, limit);
	}

	/**
	 * Soma um incremento à quantidade atual sem permitir estouro numérico.
	 *
	 * @param increment quantidade a adicionar
	 * @return nova quantidade com o valor somado
	 * @throws DomainValidationException se o incremento for nulo
	 * @throws InvalidCartQuantityException se a soma exceder o limite ou o intervalo de {@code int}
	 */
	public CartQuantity plus(CartQuantity increment) {
		if (increment == null) {
			throw new DomainValidationException("Cart quantity increment is required");
		}
		try {
			return new CartQuantity(Math.addExact(value, increment.value), increment.limit);
		} catch (ArithmeticException exception) {
			throw new InvalidCartQuantityException("Cart quantity exceeds the supported range");
		}
	}
}
