package com.spacefit.customer.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Minimal v1 payload for the creation of a Customer.
 *
 * @param customerId identificador do Customer criado
 * @param userId identificador externo único do usuário no Identity
 * @param createdAt instante de criação do Customer
 */
public record CustomerCreatedPayload(UUID customerId, UUID userId, Instant createdAt) {

	/**
	 * Valida a presença dos campos obrigatórios do payload.
	 *
	 * @throws NullPointerException se algum campo for nulo
	 */
	public CustomerCreatedPayload {
		customerId = Objects.requireNonNull(customerId, "Customer id is required");
		userId = Objects.requireNonNull(userId, "User id is required");
		createdAt = Objects.requireNonNull(createdAt, "Customer creation timestamp is required");
	}
}
