package com.spacefit.cart.domain;

/**
 * Raiz das falhas causadas por conflito entre a operação pedida e o estado atual do carrinho.
 */
public abstract class CartConflictException extends CartDomainException {

	/**
	 * Cria um conflito de estado.
	 *
	 * @param message descrição do conflito
	 */
	protected CartConflictException(String message) {
		super(message);
	}
}
