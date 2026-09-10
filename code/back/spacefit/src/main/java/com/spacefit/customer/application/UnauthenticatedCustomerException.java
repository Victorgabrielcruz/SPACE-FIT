package com.spacefit.customer.application;

/**
 * Exceção lançada quando uma operação exige um ator autenticado, mas nenhum
 * ator está presente no contexto atual.
 *
 * <p>É mapeada pelo {@code CustomerExceptionHandler} para
 * {@code 401 UNAUTHORIZED} com o código de erro {@code UNAUTHENTICATED}.</p>
 */
public final class UnauthenticatedCustomerException extends CustomerApplicationException {

	/** Constrói a exceção com a mensagem padrão de autenticação exigida. */
	public UnauthenticatedCustomerException() {
		super("Authentication is required");
	}
}
