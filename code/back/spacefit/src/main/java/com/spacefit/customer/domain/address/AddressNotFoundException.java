package com.spacefit.customer.domain.address;

import com.spacefit.customer.domain.CustomerDomainException;

import java.util.UUID;

/**
 * Exceção lançada quando um endereço não é encontrado entre os endereços do
 * Customer consultado.
 *
 * <p>É mapeada pelo {@code CustomerExceptionHandler} para {@code 404 NOT_FOUND}
 * com o código de erro {@code ADDRESS_NOT_FOUND}.</p>
 */
public final class AddressNotFoundException extends CustomerDomainException {

	/**
	 * Constrói a exceção referenciando o identificador do endereço não localizado.
	 *
	 * @param addressId identificador do endereço não encontrado
	 */
	public AddressNotFoundException(UUID addressId) {
		super("Address not found: " + addressId);
	}
}
