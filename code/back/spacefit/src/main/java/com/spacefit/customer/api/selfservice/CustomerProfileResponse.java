package com.spacefit.customer.api.selfservice;

import com.spacefit.customer.application.model.CustomerProfileView;

import java.time.Instant;
import java.util.UUID;

public record CustomerProfileResponse(UUID id, String fullName, String phone, boolean active,
		Instant createdAt, Instant updatedAt, long version) {

	static CustomerProfileResponse from(CustomerProfileView view) {
		return new CustomerProfileResponse(view.id(), view.fullName(), view.phone(), view.active(),
				view.createdAt(), view.updatedAt(), view.version());
	}
}
