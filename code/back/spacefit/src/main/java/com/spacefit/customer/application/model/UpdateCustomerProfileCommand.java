package com.spacefit.customer.application.model;

import java.util.Objects;
import java.util.UUID;

public record UpdateCustomerProfileCommand(String fullName, String phone, UUID correlationId) {

	public UpdateCustomerProfileCommand {
		correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
	}
}
