package com.spacefit.customer.api.selfservice;

import com.spacefit.customer.application.model.AddressInput;

final class AddressRequestMapper {

	private AddressRequestMapper() {
	}

	static AddressInput toInput(CreateAddressRequest request) {
		return new AddressInput(request.label(), request.recipientName(), request.postalCode(), request.street(),
				request.number(), request.complement(), request.neighborhood(), request.city(), request.state(),
				request.country());
	}

	static AddressInput toInput(UpdateAddressRequest request) {
		return new AddressInput(request.label(), request.recipientName(), request.postalCode(), request.street(),
				request.number(), request.complement(), request.neighborhood(), request.city(), request.state(),
				request.country());
	}
}
