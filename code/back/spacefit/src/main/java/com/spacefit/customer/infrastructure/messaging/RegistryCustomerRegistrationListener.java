package com.spacefit.customer.infrastructure.messaging;

import com.spacefit.customer.CustomerRegistrationApi;
import com.spacefit.customer.CustomerRegistrationCommand;
import com.spacefit.customer.CustomerRegistrationResult;
import com.spacefit.customer.application.CustomerAlreadyExistsException;
import com.spacefit.customer.domain.DomainValidationException;
import com.spacefit.messaging.CustomerRegisteredEvent;
import com.spacefit.messaging.CustomerRegistrationFailedEvent;
import com.spacefit.messaging.CustomerRegistrationRequestedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.UUID;

/** New registrations use only the internal Modulith publication registry. */
@Component
class RegistryCustomerRegistrationListener {
	private final CustomerRegistrationApi customers;
	private final ApplicationEventPublisher events;
	private final Clock clock;

	RegistryCustomerRegistrationListener(CustomerRegistrationApi customers,
			ApplicationEventPublisher events, Clock clock) {
		this.customers = customers;
		this.events = events;
		this.clock = clock;
	}

	@ApplicationModuleListener
	public void on(CustomerRegistrationRequestedEvent request) {
		try {
			CustomerRegistrationResult result = customers.register(new CustomerRegistrationCommand(
					request.userId(), request.fullName(), request.phone(), request.correlationId()));
			registered(request, result.customerId());
		} catch (CustomerAlreadyExistsException priorRegistration) {
			// A historical request may be replayed after the customer changes their profile.
			// The immutable obligation is the Identity user, not mutable name/phone.
			UUID customerId = customers.findCustomerIdByUserId(request.userId())
					.orElseThrow(() -> priorRegistration);
			registered(request, customerId);
		} catch (DomainValidationException invalidRequest) {
			events.publishEvent(new CustomerRegistrationFailedEvent(UUID.randomUUID(),
					request.correlationId(), request.userId(), "CUSTOMER_DATA_INVALID", clock.instant()));
		}
	}

	private void registered(CustomerRegistrationRequestedEvent request, UUID customerId) {
		events.publishEvent(new CustomerRegisteredEvent(UUID.randomUUID(), request.correlationId(),
				request.userId(), customerId, clock.instant()));
	}
}
