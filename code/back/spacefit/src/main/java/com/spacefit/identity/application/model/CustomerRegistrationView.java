package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.user.CustomerRegistrationStatus;

import java.util.UUID;

public record CustomerRegistrationView(UUID requestId, UUID userId, UUID customerId,
		CustomerRegistrationStatus status) {
}
