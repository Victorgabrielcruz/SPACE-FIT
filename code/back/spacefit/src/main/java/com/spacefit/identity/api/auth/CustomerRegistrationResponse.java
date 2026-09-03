package com.spacefit.identity.api.auth;

import com.spacefit.identity.application.model.CustomerRegistrationView;
import com.spacefit.identity.domain.user.CustomerRegistrationStatus;

import java.util.UUID;

public record CustomerRegistrationResponse(UUID requestId, UUID userId, UUID customerId,
		CustomerRegistrationStatus status) {

	static CustomerRegistrationResponse from(CustomerRegistrationView view) {
		return new CustomerRegistrationResponse(view.requestId(), view.userId(), view.customerId(), view.status());
	}
}
