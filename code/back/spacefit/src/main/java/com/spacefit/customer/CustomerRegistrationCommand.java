package com.spacefit.customer;

import java.util.Objects;
import java.util.UUID;

/**
 * Comando público usado pelo módulo Identity para solicitar o cadastro
 * comercial de um cliente através de {@link CustomerRegistrationApi#register}.
 * O registro resultante é idempotente por {@code userId} (regra 1 do
 * domínio: "Um userId corresponde a no máximo um Customer").
 *
 * @param userId identificador externo único do usuário no Identity
 * @param fullName nome completo do cliente a ser cadastrado
 * @param phone telefone em formato bruto, opcional (pode ser {@code null})
 * @param correlationId identificador de correlação da requisição de origem
 */
public record CustomerRegistrationCommand(UUID userId, String fullName, String phone, UUID correlationId) {

	/**
	 * Valida a presença dos campos obrigatórios do comando.
	 *
	 * @throws NullPointerException se {@code userId}, {@code fullName} ou
	 *     {@code correlationId} forem nulos
	 */
	public CustomerRegistrationCommand {
		userId = Objects.requireNonNull(userId, "User id is required");
		fullName = Objects.requireNonNull(fullName, "Full name is required");
		correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
	}
}
