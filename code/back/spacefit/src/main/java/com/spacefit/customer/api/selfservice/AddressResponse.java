package com.spacefit.customer.api.selfservice;

import com.spacefit.customer.application.model.AddressView;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO de resposta self-service, retornado por {@link CustomerAddressController}
 * com o estado completo de um endereço do cliente autenticado. Não expõe
 * {@code customerId} nem {@code userId}.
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
 * @param primary indica se este é o endereço principal do cliente
 * @param createdAt instante de criação do endereço
 * @param updatedAt instante da última atualização do endereço
 */
public record AddressResponse(UUID id, String label, String recipientName, String postalCode,
		String street, String number, String complement, String neighborhood, String city, String state,
		String country, boolean primary, Instant createdAt, Instant updatedAt) {

	/**
	 * Converte a {@link AddressView} de aplicação neste DTO de resposta.
	 *
	 * @param view view de aplicação a converter
	 * @return o {@link AddressResponse} correspondente
	 */
	static AddressResponse from(AddressView view) {
		return new AddressResponse(view.id(), view.label(), view.recipientName(), view.postalCode(), view.street(),
				view.number(), view.complement(), view.neighborhood(), view.city(), view.state(), view.country(),
				view.primary(), view.createdAt(), view.updatedAt());
	}
}
