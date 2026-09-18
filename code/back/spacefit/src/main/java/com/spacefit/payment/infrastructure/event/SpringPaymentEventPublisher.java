package com.spacefit.payment.infrastructure.event;

import com.spacefit.payment.application.port.PaymentEventPublisher;
import com.spacefit.payment.events.PaymentEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Objects;

/** Publishes before commit so transactional listeners can be registered atomically. */
@Component
public class SpringPaymentEventPublisher implements PaymentEventPublisher {
	private final ApplicationEventPublisher events;

	SpringPaymentEventPublisher(ApplicationEventPublisher events) {
		this.events = events;
	}

	@Override
	public void publish(PaymentEvent event) {
		Objects.requireNonNull(event, "Payment event is required");
		if (!TransactionSynchronizationManager.isActualTransactionActive()) {
			throw new IllegalStateException("Payment events require an active transaction");
		}
		events.publishEvent(event);
	}
}
