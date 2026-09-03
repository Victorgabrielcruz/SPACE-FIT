package com.spacefit.customer.infrastructure.messaging;

import com.spacefit.customer.CustomerRegistrationApi;
import com.spacefit.customer.CustomerRegistrationCommand;
import com.spacefit.customer.CustomerRegistrationResult;
import com.spacefit.customer.application.CustomerAlreadyExistsException;
import com.spacefit.customer.domain.DomainValidationException;
import com.spacefit.messaging.BusinessMessagePublisher;
import com.spacefit.messaging.CustomerRegisteredPayload;
import com.spacefit.messaging.CustomerRegistrationFailedPayload;
import com.spacefit.messaging.CustomerRegistrationRequestedPayload;
import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.MessageHandler;
import com.spacefit.messaging.RegistrationMessageTypes;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
class CustomerRegistrationRequestedHandler implements MessageHandler {

	private final CustomerRegistrationApi customers;
	private final BusinessMessagePublisher messages;
	private final ObjectMapper mapper;

	CustomerRegistrationRequestedHandler(CustomerRegistrationApi customers,
			BusinessMessagePublisher messages, ObjectMapper mapper) {
		this.customers = customers;
		this.messages = messages;
		this.mapper = mapper;
	}

	@Override
	public String consumerName() {
		return "customer-registration-request-v1";
	}

	@Override
	public boolean supports(String eventType, int version) {
		return RegistrationMessageTypes.VERSION == version
				&& RegistrationMessageTypes.CUSTOMER_REGISTRATION_REQUESTED.equals(eventType);
	}

	@Override
	public void handle(EventEnvelope envelope) {
		CustomerRegistrationRequestedPayload payload = mapper.treeToValue(
				envelope.payload(), CustomerRegistrationRequestedPayload.class);
		if (!envelope.aggregateId().equals(payload.userId())) {
			throw new IllegalArgumentException("Registration aggregate does not match user");
		}
		try {
			CustomerRegistrationResult result = customers.register(new CustomerRegistrationCommand(
					payload.userId(), payload.fullName(), payload.phone(), envelope.correlationId()));
			messages.publish(RegistrationMessageTypes.CUSTOMER_REGISTERED,
					RegistrationMessageTypes.VERSION, envelope.correlationId(), result.userId(),
					new CustomerRegisteredPayload(result.userId(), result.customerId()));
		} catch (DomainValidationException | CustomerAlreadyExistsException permanentFailure) {
			messages.publish(RegistrationMessageTypes.CUSTOMER_REGISTRATION_FAILED,
					RegistrationMessageTypes.VERSION, envelope.correlationId(), payload.userId(),
					new CustomerRegistrationFailedPayload(payload.userId(), "CUSTOMER_DATA_INVALID"));
		}
	}
}
