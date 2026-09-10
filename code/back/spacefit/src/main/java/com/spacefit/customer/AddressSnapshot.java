package com.spacefit.customer;

import java.util.Objects;
import java.util.UUID;

/**
 * Immutable public address value copied into an Order at checkout.
 *
 * <p>Representa uma cópia congelada dos dados de entrega de um
 * {@code Address} no momento do checkout, exposta pelo módulo Customer ao
 * módulo Order através de {@link CustomerQueryApi#getAddressForCheckout}.
 * Alterações futuras ao endereço original em Customer não afetam snapshots
 * já emitidos (regra 10 do domínio: "Endereço usado no checkout vira
 * snapshot no Order; alterações futuras não o modificam").</p>
 *
 * @param addressId identificador do endereço original que originou o snapshot
 * @param recipientName nome do destinatário
 * @param postalCode CEP normalizado (8 dígitos)
 * @param street logradouro
 * @param number número do imóvel
 * @param complement complemento opcional, pode ser {@code null}
 * @param neighborhood bairro
 * @param city cidade
 * @param state sigla da UF brasileira
 * @param country país, {@code BR} no MVP
 */
public record AddressSnapshot(UUID addressId, String recipientName, String postalCode, String street,
		String number, String complement, String neighborhood, String city, String state, String country) {

	/**
	 * Valida a presença dos campos obrigatórios do snapshot.
	 *
	 * @throws NullPointerException se algum campo obrigatório (todos exceto
	 *     {@code complement}) for nulo
	 */
	public AddressSnapshot {
		addressId = Objects.requireNonNull(addressId, "Address id is required");
		recipientName = Objects.requireNonNull(recipientName, "Recipient name is required");
		postalCode = Objects.requireNonNull(postalCode, "Postal code is required");
		street = Objects.requireNonNull(street, "Street is required");
		number = Objects.requireNonNull(number, "Address number is required");
		neighborhood = Objects.requireNonNull(neighborhood, "Neighborhood is required");
		city = Objects.requireNonNull(city, "City is required");
		state = Objects.requireNonNull(state, "State is required");
		country = Objects.requireNonNull(country, "Country is required");
	}
}
