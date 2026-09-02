package com.spacefit.customer.application.model;

import java.util.Objects;
import java.util.UUID;

public record UpdateAddressCommand(UUID addressId, AddressInput address, UUID correlationId) {

	public UpdateAddressCommand {
		addressId = Objects.requireNonNull(addressId, "Address id is required");
		address = Objects.requireNonNull(address, "Address data is required");
		correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
	}
}
