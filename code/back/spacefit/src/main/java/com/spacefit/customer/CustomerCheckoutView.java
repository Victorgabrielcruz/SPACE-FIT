package com.spacefit.customer;

import java.util.Objects;
import java.util.UUID;

/**
 * Visão pública mínima de um Customer para uso no checkout, exposta pelo
 * módulo Customer a outros módulos (por exemplo, Order) através de
 * {@link CustomerQueryApi#getForCheckout}. Só é retornada para clientes
 * ativos (regra 3 do domínio).
 *
 * @param customerId identificador do Customer
 * @param displayName nome de exibição do cliente
 * @param phone telefone normalizado, ou {@code null} se ausente
 */
public record CustomerCheckoutView(UUID customerId, String displayName, String phone) {

	/**
	 * Valida a presença dos campos obrigatórios da view.
	 *
	 * @throws NullPointerException se {@code customerId} ou {@code displayName} forem nulos
	 */
	public CustomerCheckoutView {
		customerId = Objects.requireNonNull(customerId, "Customer id is required");
		displayName = Objects.requireNonNull(displayName, "Customer display name is required");
	}
}
