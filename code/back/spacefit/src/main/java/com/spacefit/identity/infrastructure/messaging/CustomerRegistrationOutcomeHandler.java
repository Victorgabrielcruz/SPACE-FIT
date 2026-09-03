package com.spacefit.identity.infrastructure.messaging;

import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.user.User;
import com.spacefit.messaging.CustomerRegisteredPayload;
import com.spacefit.messaging.CustomerRegistrationFailedPayload;
import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.MessageHandler;
import com.spacefit.messaging.RegistrationMessageTypes;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;

@Component
class CustomerRegistrationOutcomeHandler implements MessageHandler {

	private final UserRepository users;
	private final ObjectMapper mapper;
	private final Clock clock;

	CustomerRegistrationOutcomeHandler(UserRepository users, ObjectMapper mapper, Clock clock) {
		this.users = users;
		this.mapper = mapper;
		this.clock = clock;
	}

	@Override
	public String consumerName() {
		return "identity-customer-registration-outcome-v1";
	}

	@Override
	public boolean supports(String eventType, int version) {
		return version == RegistrationMessageTypes.VERSION
				&& (RegistrationMessageTypes.CUSTOMER_REGISTERED.equals(eventType)
				|| RegistrationMessageTypes.CUSTOMER_REGISTRATION_FAILED.equals(eventType));
	}

	@Override
	public void handle(EventEnvelope envelope) {
		if (RegistrationMessageTypes.CUSTOMER_REGISTERED.equals(envelope.eventType())) {
			CustomerRegisteredPayload payload = mapper.treeToValue(envelope.payload(), CustomerRegisteredPayload.class);
			requireMatchingAggregate(envelope, payload.userId());
			User user = users.findById(payload.userId())
					.orElseThrow(() -> new IllegalStateException("Registration user does not exist"));
			user.completeCustomerRegistration(payload.customerId(), clock.instant());
			users.save(user);
			return;
		}
		CustomerRegistrationFailedPayload payload = mapper.treeToValue(
				envelope.payload(), CustomerRegistrationFailedPayload.class);
		requireMatchingAggregate(envelope, payload.userId());
		User user = users.findById(payload.userId())
				.orElseThrow(() -> new IllegalStateException("Registration user does not exist"));
		user.failCustomerRegistration(clock.instant());
		users.save(user);
	}

	private static void requireMatchingAggregate(EventEnvelope envelope, java.util.UUID userId) {
		if (!envelope.aggregateId().equals(userId)) {
			throw new IllegalArgumentException("Registration aggregate does not match user");
		}
	}
}
