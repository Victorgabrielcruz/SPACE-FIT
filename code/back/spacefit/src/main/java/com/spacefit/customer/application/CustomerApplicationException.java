package com.spacefit.customer.application;

/**
 * Superclasse abstrata de todas as exceções da camada de aplicação do módulo
 * Customer.
 *
 * <p>Diferencia-se das exceções de domínio ({@code CustomerDomainException})
 * por representar falhas de orquestração de casos de uso (autorização,
 * autenticação, conflitos de existência), e não violações de invariantes do
 * agregado. É tratada de forma unificada pelo {@code CustomerExceptionHandler}.</p>
 */
public abstract class CustomerApplicationException extends RuntimeException {

	/**
	 * Constrói a exceção com a mensagem técnica que descreve a falha de
	 * aplicação.
	 *
	 * @param message descrição da falha
	 */
	protected CustomerApplicationException(String message) {
		super(message);
	}
}
