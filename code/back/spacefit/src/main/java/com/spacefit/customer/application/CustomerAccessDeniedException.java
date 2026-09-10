package com.spacefit.customer.application;

/**
 * Exceção lançada quando o ator autenticado não possui a authority exigida
 * para executar a operação de aplicação solicitada.
 *
 * <p>É mapeada pelo {@code CustomerExceptionHandler} para {@code 403 FORBIDDEN}
 * com o código de erro {@code ACCESS_DENIED}.</p>
 */
public final class CustomerAccessDeniedException extends CustomerApplicationException {

	/** Constrói a exceção com a mensagem padrão de permissão insuficiente. */
	public CustomerAccessDeniedException() {
		super("The current user cannot perform this customer operation");
	}
}
