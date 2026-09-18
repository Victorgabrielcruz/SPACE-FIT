package com.spacefit.payment.infrastructure.messaging;

import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.MessageHandler;
import com.spacefit.payment.PaymentAttemptMessageTypes;
import com.spacefit.payment.PaymentAttemptRequestedPayload;
import com.spacefit.payment.application.PaymentProviderTemporaryException;
import com.spacefit.payment.application.ProcessQueuedPaymentAttempt;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/** Shared local/AWS inbound entry point; only the Fake provider is processed until its remote adapter exists. */
@Component
public class PaymentAttemptRequestedHandler implements MessageHandler {
	private final ProcessQueuedPaymentAttempt processor;
	private final ObjectMapper mapper;

	public PaymentAttemptRequestedHandler(ProcessQueuedPaymentAttempt processor, ObjectMapper mapper) {
		this.processor = processor;
		this.mapper = mapper;
	}

	@Override
	public String consumerName() {
		return "payment-attempt-requested-v1";
	}

	@Override
	public boolean supports(String eventType, int version) {
		return PaymentAttemptMessageTypes.VERSION == version
				&& PaymentAttemptMessageTypes.ATTEMPT_REQUESTED.equals(eventType);
	}

	@Override
	public void handle(EventEnvelope envelope) {
		PaymentAttemptRequestedPayload payload = mapper.treeToValue(envelope.payload(),
				PaymentAttemptRequestedPayload.class);
		if (!envelope.aggregateId().equals(payload.attemptId())) {
			throw new IllegalArgumentException("Payment attempt message aggregate does not match attempt id");
		}
		if (!processor.process(payload, envelope.correlationId())) {
			throw new PaymentProviderTemporaryException();
		}
	}
}
