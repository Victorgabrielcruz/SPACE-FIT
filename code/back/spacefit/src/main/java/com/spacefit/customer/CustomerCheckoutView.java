package com.spacefit.customer;

import java.util.Objects;
import java.util.UUID;

public record CustomerCheckoutView(UUID customerId, String displayName, String phone) {

	public CustomerCheckoutView {
		customerId = Objects.requireNonNull(customerId, "Customer id is required");
		displayName = Objects.requireNonNull(displayName, "Customer display name is required");
	}
}
