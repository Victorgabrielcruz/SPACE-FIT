package com.spacefit.customer.application;

import java.util.UUID;

/**
 * Exceção lançada quando o registro idempotente de cadastro detecta que já
 * existe um Customer para o {@code userId} informado, mas com dados
 * incompatíveis com a requisição atual (regra 1: "Um userId corresponde a no
 * máximo um Customer").
 *
 * <p>É mapeada pelo {@code CustomerExceptionHandler} para {@code 409 CONFLICT}
 * com o código de erro {@code CUSTOMER_ALREADY_EXISTS}.</p>
 */
public final class CustomerAlreadyExistsException extends CustomerApplicationException {

	/**
	 * Constrói a exceção referenciando o {@code userId} em conflito.
	 *
	 * @param userId identificador externo do usuário cujo cadastro conflitou
	 */
	public CustomerAlreadyExistsException(UUID userId) {
		super("A different customer profile already exists for user: " + userId);
	}
}
