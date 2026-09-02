package com.spacefit.customer.api.admin;

import com.spacefit.customer.application.model.CustomerAdminView;

import java.time.Instant;
import java.util.UUID;

public record CustomerAdminResponse(UUID id, UUID userId, String fullName, String phone, boolean active,
		Instant createdAt, Instant updatedAt, long version) {

	static CustomerAdminResponse from(CustomerAdminView view) {
		return new CustomerAdminResponse(view.id(), view.userId(), view.fullName(), view.phone(), view.active(),
				view.createdAt(), view.updatedAt(), view.version());
	}
}
