package com.spacefit.customer;

import java.util.Objects;
import java.util.UUID;

/**
 * Resultado público do cadastro comercial de um cliente, retornado por
 * {@link CustomerRegistrationApi#register}. Representa tanto a criação de um
 * novo Customer quanto o retorno idempotente de um Customer já existente
 * para o mesmo {@code userId}.
 *
 * @param customerId identificador do Customer criado ou já existente
 * @param userId identificador externo único do usuário no Identity
 */
public record CustomerRegistrationResult(UUID customerId, UUID userId) {

	/**
	 * Valida a presença dos campos obrigatórios do resultado.
	 *
	 * @throws NullPointerException se {@code customerId} ou {@code userId} forem nulos
	 */
	public CustomerRegistrationResult {
		customerId = Objects.requireNonNull(customerId, "Customer id is required");
		userId = Objects.requireNonNull(userId, "User id is required");
	}
}
