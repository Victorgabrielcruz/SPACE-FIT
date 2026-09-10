package com.spacefit.customer.application;

import java.util.UUID;

/**
 * Exceção lançada quando nenhum Customer é encontrado para o identificador ou
 * contexto solicitado.
 *
 * <p>É mapeada pelo {@code CustomerExceptionHandler} para {@code 404 NOT_FOUND}
 * com o código de erro {@code CUSTOMER_NOT_FOUND}.</p>
 */
public final class CustomerNotFoundException extends CustomerApplicationException {

	/**
	 * Constrói a exceção referenciando o identificador do cliente não
	 * encontrado.
	 *
	 * @param customerId identificador do cliente não encontrado
	 */
	public CustomerNotFoundException(UUID customerId) {
		super("Customer not found: " + customerId);
	}

	/**
	 * Cria a exceção para o caso em que o próprio usuário autenticado não
	 * possui um Customer associado.
	 *
	 * @return a exceção com mensagem apropriada ao contexto self-service
	 */
	public static CustomerNotFoundException forCurrentUser() {
		return new CustomerNotFoundException("Customer profile was not found for the current user");
	}

	private CustomerNotFoundException(String message) {
		super(message);
	}
}
