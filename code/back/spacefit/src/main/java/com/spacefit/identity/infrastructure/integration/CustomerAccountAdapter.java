package com.spacefit.identity.infrastructure.integration;

import com.spacefit.customer.CustomerRegistrationApi;
import com.spacefit.customer.CustomerRegistrationCommand;
import com.spacefit.identity.application.port.CustomerAccountPort;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
final class CustomerAccountAdapter implements CustomerAccountPort {

	private final CustomerRegistrationApi customers;

	CustomerAccountAdapter(CustomerRegistrationApi customers) {
		this.customers = customers;
	}

	@Override
	public UUID createForUser(UUID userId, String fullName, String phone, UUID correlationId) {
		return customers.register(new CustomerRegistrationCommand(userId, fullName, phone, correlationId)).customerId();
	}

	@Override
	public Optional<UUID> findCustomerIdByUserId(UUID userId) {
		return customers.findCustomerIdByUserId(userId);
	}
}
