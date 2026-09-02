package com.spacefit.customer;

import java.util.Objects;
import java.util.UUID;

public record CustomerSummary(UUID customerId, String displayName, boolean active) {

	public CustomerSummary {
		customerId = Objects.requireNonNull(customerId, "Customer id is required");
		displayName = Objects.requireNonNull(displayName, "Customer display name is required");
	}
}
