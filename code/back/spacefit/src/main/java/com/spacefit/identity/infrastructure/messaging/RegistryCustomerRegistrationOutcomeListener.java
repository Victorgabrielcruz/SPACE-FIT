package com.spacefit.identity.infrastructure.messaging;

import com.spacefit.messaging.CustomerRegisteredEvent;
import com.spacefit.messaging.CustomerRegistrationFailedEvent;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/** Registry-backed outcomes; legacy envelopes are consumed by the separate drain handler. */
@Component
class RegistryCustomerRegistrationOutcomeListener {
	private final CustomerRegistrationOutcomeService outcomes;

	RegistryCustomerRegistrationOutcomeListener(CustomerRegistrationOutcomeService outcomes) {
		this.outcomes = outcomes;
	}

	@ApplicationModuleListener
	public void on(CustomerRegisteredEvent outcome) {
		outcomes.registered(outcome.userId(), outcome.customerId());
	}

	@ApplicationModuleListener
	public void on(CustomerRegistrationFailedEvent outcome) {
		outcomes.failed(outcome.userId());
	}
}
