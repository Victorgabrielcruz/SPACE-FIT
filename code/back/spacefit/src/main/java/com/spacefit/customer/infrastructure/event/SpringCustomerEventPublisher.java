package com.spacefit.customer.infrastructure.event;

import com.spacefit.customer.application.port.CustomerEventPublisher;
import com.spacefit.customer.event.CustomerEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Objects;

@Component
class SpringCustomerEventPublisher implements CustomerEventPublisher {

	private final ApplicationEventPublisher events;

	SpringCustomerEventPublisher(ApplicationEventPublisher events) {
		this.events = events;
	}

	@Override
	public void publish(CustomerEvent event) {
		Objects.requireNonNull(event, "Customer event is required");
		if (TransactionSynchronizationManager.isActualTransactionActive()
				&& TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					events.publishEvent(event);
				}
			});
			return;
		}
		events.publishEvent(event);
	}
}
