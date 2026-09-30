package com.spacefit.identity.infrastructure.messaging;

import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.user.User;
import com.spacefit.identity.domain.user.CustomerRegistrationStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.UUID;

/** Applies either registry or historical transport outcomes against the same User invariant. */
@Service
class CustomerRegistrationOutcomeService {
	private static final Logger LOGGER = LoggerFactory.getLogger(CustomerRegistrationOutcomeService.class);
	private final UserRepository users;
	private final Clock clock;

	CustomerRegistrationOutcomeService(UserRepository users, Clock clock) {
		this.users = users;
		this.clock = clock;
	}

	void registered(UUID userId, UUID customerId) {
		User user = users.findById(userId)
				.orElseThrow(() -> new IllegalStateException("Registration user does not exist"));
		user.completeCustomerRegistration(customerId, clock.instant());
		users.save(user);
	}

	void failed(UUID userId) {
		User user = users.findById(userId)
				.orElseThrow(() -> new IllegalStateException("Registration user does not exist"));
		if (user.customerRegistrationStatus() == CustomerRegistrationStatus.ACTIVE) {
			LOGGER.warn("Stale registration failure ignored for active userId={}", userId);
			return;
		}
		user.failCustomerRegistration(clock.instant());
		users.save(user);
	}
}
