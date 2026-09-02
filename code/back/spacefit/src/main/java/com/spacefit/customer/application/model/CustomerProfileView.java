package com.spacefit.customer.application.model;

import com.spacefit.customer.domain.customer.Customer;

import java.time.Instant;
import java.util.UUID;

public record CustomerProfileView(UUID id, String fullName, String phone, boolean active,
		Instant createdAt, Instant updatedAt, long version) {

	public static CustomerProfileView from(Customer customer) {
		return new CustomerProfileView(customer.id(), customer.fullName(),
				customer.phone() == null ? null : customer.phone().value(), customer.active(),
				customer.createdAt(), customer.updatedAt(), customer.version());
	}
}
