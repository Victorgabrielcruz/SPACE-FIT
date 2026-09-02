package com.spacefit.customer.application.model;

import com.spacefit.customer.domain.customer.Customer;

import java.time.Instant;
import java.util.UUID;

public record CustomerAdminView(UUID id, UUID userId, String fullName, String phone, boolean active,
		Instant createdAt, Instant updatedAt, long version) {

	public static CustomerAdminView from(Customer customer) {
		return new CustomerAdminView(customer.id(), customer.userId(), customer.fullName(),
				customer.phone() == null ? null : customer.phone().value(), customer.active(),
				customer.createdAt(), customer.updatedAt(), customer.version());
	}
}
