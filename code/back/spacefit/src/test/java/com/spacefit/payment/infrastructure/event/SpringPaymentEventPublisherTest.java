package com.spacefit.payment.infrastructure.event;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.events.PaymentCreatedEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class SpringPaymentEventPublisherTest {
	@AfterEach
	void clearTransaction() {
		TransactionSynchronizationManager.setActualTransactionActive(false);
	}

	@Test
	void publishesWithinTransactionForModulithRegistration() {
		ApplicationEventPublisher springEvents = mock(ApplicationEventPublisher.class);
		SpringPaymentEventPublisher publisher = new SpringPaymentEventPublisher(springEvents);
		PaymentCreatedEvent event = event();
		TransactionSynchronizationManager.setActualTransactionActive(true);

		publisher.publish(event);

		verify(springEvents).publishEvent(event);
	}

	@Test
	void refusesPublicationOutsideTransaction() {
		ApplicationEventPublisher springEvents = mock(ApplicationEventPublisher.class);
		SpringPaymentEventPublisher publisher = new SpringPaymentEventPublisher(springEvents);

		assertThrows(IllegalStateException.class, () -> publisher.publish(event()));
		verifyNoInteractions(springEvents);
	}

	@Test
	void rejectsAnUnsupportedEventVersion() {
		PaymentCreatedEvent event = event();
		assertThrows(IllegalArgumentException.class, () -> new PaymentCreatedEvent(event.eventId(),
				event.correlationId(), event.paymentId(), event.referenceType(), event.referenceId(),
				event.provider(), event.amount(), event.currency(), event.occurredAt(),
				event.eventType(), 2));
	}

	private static PaymentCreatedEvent event() {
		return new PaymentCreatedEvent(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
				PaymentReferenceType.ORDER, UUID.randomUUID(), PaymentProviderType.FAKE,
				new BigDecimal("25.00"), "BRL", Instant.parse("2026-09-13T12:00:00Z"),
				PaymentCreatedEvent.EVENT_TYPE, PaymentCreatedEvent.VERSION);
	}
}
