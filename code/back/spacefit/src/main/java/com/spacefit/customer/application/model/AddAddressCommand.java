package com.spacefit.customer.application.model;

import java.util.Objects;
import java.util.UUID;

public record AddAddressCommand(AddressInput address, boolean primary, UUID correlationId) {

	public AddAddressCommand {
		address = Objects.requireNonNull(address, "Address data is required");
		correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
	}
}
