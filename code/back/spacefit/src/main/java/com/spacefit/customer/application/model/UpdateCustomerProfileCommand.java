package com.spacefit.customer.application.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Comando de aplicação para o caso de uso {@code UpdateOwnCustomerProfile},
 * que atualiza o nome completo e/ou telefone do Customer autenticado.
 *
 * @param fullName novo nome completo do cliente
 * @param phone novo telefone em formato bruto, ou {@code null}/vazio para remover
 * @param correlationId identificador de correlação da requisição
 */
public record UpdateCustomerProfileCommand(String fullName, String phone, UUID correlationId) {

	/**
	 * Valida a presença do identificador de correlação do comando.
	 *
	 * @throws NullPointerException se {@code correlationId} for nulo
	 */
	public UpdateCustomerProfileCommand {
		correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
	}
}
