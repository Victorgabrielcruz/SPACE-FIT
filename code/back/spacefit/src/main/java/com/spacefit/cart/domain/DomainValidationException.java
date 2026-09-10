package com.spacefit.cart.domain;

/** Indica que dados fornecidos ao domínio não satisfazem suas invariantes. */
public class DomainValidationException extends CartDomainException {

	/**
	 * Cria a exceção para a validação informada.
	 *
	 * @param message descrição da validação que falhou
	 */
	public DomainValidationException(String message) {
		super(message);
	}
}
