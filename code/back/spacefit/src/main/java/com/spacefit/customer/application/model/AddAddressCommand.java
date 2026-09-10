package com.spacefit.customer.application.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Comando de aplicação para o caso de uso {@code AddAddress}, que adiciona
 * um novo endereço ao Customer autenticado.
 *
 * @param address dados de entrada do endereço a ser criado
 * @param primary indica se o endereço deve ser explicitamente promovido a
 *     principal (a promoção automática do primeiro endereço, regra 8, ocorre
 *     independentemente deste valor)
 * @param correlationId identificador de correlação da requisição
 */
public record AddAddressCommand(AddressInput address, boolean primary, UUID correlationId) {

	/**
	 * Valida a presença dos campos obrigatórios do comando.
	 *
	 * @throws NullPointerException se {@code address} ou {@code correlationId} forem nulos
	 */
	public AddAddressCommand {
		address = Objects.requireNonNull(address, "Address data is required");
		correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
	}
}
