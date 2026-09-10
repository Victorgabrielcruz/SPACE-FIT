package com.spacefit.cart.domain;

/**
 * Raiz das exceções produzidas pelas regras de domínio do carrinho.
 *
 * <p>Permite que as camadas externas tratem falhas de domínio sem depender de
 * cada exceção concreta.</p>
 */
public abstract class CartDomainException extends RuntimeException {

	/**
	 * Cria uma falha de domínio com uma mensagem explicativa.
	 *
	 * @param message descrição da regra violada
	 */
	protected CartDomainException(String message) {
		super(message);
	}
}
