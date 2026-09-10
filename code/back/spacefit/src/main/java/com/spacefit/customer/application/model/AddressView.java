package com.spacefit.customer.application.model;

import com.spacefit.customer.domain.address.Address;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO de leitura da camada de aplicação representando o estado completo de um
 * endereço do Customer, retornado pelos casos de uso self-service de
 * endereço.
 *
 * @param id identificador do endereço
 * @param label rótulo opcional (por exemplo, "Casa")
 * @param recipientName nome do destinatário
 * @param postalCode CEP normalizado (8 dígitos)
 * @param street logradouro
 * @param number número do imóvel
 * @param complement complemento opcional
 * @param neighborhood bairro
 * @param city cidade
 * @param state sigla da UF brasileira
 * @param country país, {@code BR} no MVP
 * @param primary indica se este é o endereço principal do Customer
 * @param createdAt instante de criação do endereço
 * @param updatedAt instante da última atualização do endereço
 */
public record AddressView(UUID id, String label, String recipientName, String postalCode, String street,
		String number, String complement, String neighborhood, String city, String state, String country,
		boolean primary, Instant createdAt, Instant updatedAt) {

	/**
	 * Converte um {@link Address} de domínio nesta view de aplicação.
	 *
	 * @param address endereço de domínio a converter
	 * @return a {@link AddressView} correspondente
	 */
	public static AddressView from(Address address) {
		return new AddressView(address.id(), address.label(), address.recipientName(), address.postalCode().value(),
				address.street(), address.number(), address.complement(), address.neighborhood(), address.city(),
				address.state().name(), address.country(), address.primary(), address.createdAt(), address.updatedAt());
	}
}
