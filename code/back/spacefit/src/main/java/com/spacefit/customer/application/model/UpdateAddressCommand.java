package com.spacefit.customer.application.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Comando de aplicação para o caso de uso {@code UpdateAddress}, que atualiza
 * os dados cadastrais de um endereço existente do Customer autenticado.
 *
 * @param addressId identificador do endereço a atualizar
 * @param address novos dados de entrada do endereço
 * @param correlationId identificador de correlação da requisição
 */
public record UpdateAddressCommand(UUID addressId, AddressInput address, UUID correlationId) {

	/**
	 * Valida a presença dos campos obrigatórios do comando.
	 *
	 * @throws NullPointerException se {@code addressId}, {@code address} ou
	 *     {@code correlationId} forem nulos
	 */
	public UpdateAddressCommand {
		addressId = Objects.requireNonNull(addressId, "Address id is required");
		address = Objects.requireNonNull(address, "Address data is required");
		correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
	}
}
