package com.spacefit.customer.api.selfservice;

import com.spacefit.customer.application.model.AddressInput;

/**
 * Mapeador utilitário package-private que converte os DTOs de requisição
 * self-service de endereço ({@link CreateAddressRequest},
 * {@link UpdateAddressRequest}) no {@link AddressInput} consumido pela
 * camada de aplicação.
 */
final class AddressRequestMapper {

	private AddressRequestMapper() {
	}

	/**
	 * Converte uma requisição de criação de endereço em {@link AddressInput}.
	 *
	 * @param request requisição de criação já validada
	 * @return o {@link AddressInput} correspondente
	 */
	static AddressInput toInput(CreateAddressRequest request) {
		return new AddressInput(request.label(), request.recipientName(), request.postalCode(), request.street(),
				request.number(), request.complement(), request.neighborhood(), request.city(), request.state(),
				request.country());
	}

	/**
	 * Converte uma requisição de atualização de endereço em {@link AddressInput}.
	 *
	 * @param request requisição de atualização já validada
	 * @return o {@link AddressInput} correspondente
	 */
	static AddressInput toInput(UpdateAddressRequest request) {
		return new AddressInput(request.label(), request.recipientName(), request.postalCode(), request.street(),
				request.number(), request.complement(), request.neighborhood(), request.city(), request.state(),
				request.country());
	}
}
