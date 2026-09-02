package com.spacefit.customer.infrastructure.event;

import com.spacefit.customer.event.CustomerCreatedEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class SpringCustomerEventPublisherTest {

	@AfterEach
	void clearTransactionState() {
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.clearSynchronization();
		}
		TransactionSynchronizationManager.setActualTransactionActive(false);
	}

	@Test
	void publishesOnlyAfterTheActiveTransactionCommits() {
		ApplicationEventPublisher springEvents = mock(ApplicationEventPublisher.class);
		SpringCustomerEventPublisher publisher = new SpringCustomerEventPublisher(springEvents);
		CustomerCreatedEvent event = event();
		TransactionSynchronizationManager.setActualTransactionActive(true);
		TransactionSynchronizationManager.initSynchronization();

		publisher.publish(event);

		verify(springEvents, never()).publishEvent(event);
		TransactionSynchronizationManager.getSynchronizations()
				.forEach(TransactionSynchronization::afterCommit);
		verify(springEvents).publishEvent(event);
	}

	@Test
	void doesNotPublishWhenTheActiveTransactionRollsBack() {
		ApplicationEventPublisher springEvents = mock(ApplicationEventPublisher.class);
		SpringCustomerEventPublisher publisher = new SpringCustomerEventPublisher(springEvents);
		CustomerCreatedEvent event = event();
		TransactionSynchronizationManager.setActualTransactionActive(true);
		TransactionSynchronizationManager.initSynchronization();

		publisher.publish(event);
		TransactionSynchronizationManager.getSynchronizations()
				.forEach(synchronization -> synchronization.afterCompletion(
						TransactionSynchronization.STATUS_ROLLED_BACK));

		verify(springEvents, never()).publishEvent(event);
	}

	@Test
	void publishesImmediatelyWhenThereIsNoTransaction() {
		ApplicationEventPublisher springEvents = mock(ApplicationEventPublisher.class);
		SpringCustomerEventPublisher publisher = new SpringCustomerEventPublisher(springEvents);
		CustomerCreatedEvent event = event();

		publisher.publish(event);

		verify(springEvents).publishEvent(event);
	}

	private static CustomerCreatedEvent event() {
		return CustomerCreatedEvent.create(UUID.randomUUID(), UUID.randomUUID(),
				UUID.randomUUID(), UUID.randomUUID(), Instant.parse("2026-09-02T12:00:00Z"));
	}
}
