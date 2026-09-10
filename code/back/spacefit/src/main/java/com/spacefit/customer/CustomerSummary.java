package com.spacefit.customer;

import java.util.Objects;
import java.util.UUID;

/**
 * Resumo público mínimo de um Customer, retornado por
 * {@link CustomerQueryApi#findByUserId} para outros módulos que precisem
 * apenas identificar e exibir o cliente associado a um usuário, sem expor o
 * agregado de domínio completo.
 *
 * @param customerId identificador do Customer
 * @param displayName nome de exibição do cliente
 * @param active indica se o Customer está ativo para checkout
 */
public record CustomerSummary(UUID customerId, String displayName, boolean active) {

	/**
	 * Valida a presença dos campos obrigatórios do resumo.
	 *
	 * @throws NullPointerException se {@code customerId} ou {@code displayName} forem nulos
	 */
	public CustomerSummary {
		customerId = Objects.requireNonNull(customerId, "Customer id is required");
		displayName = Objects.requireNonNull(displayName, "Customer display name is required");
	}
}
