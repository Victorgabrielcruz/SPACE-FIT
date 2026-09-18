package com.spacefit.payment.application;

import com.spacefit.payment.CreatePendingPaymentCommand;
import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.application.port.PaymentEventPublisher;
import com.spacefit.payment.application.port.PaymentIdGenerator;
import com.spacefit.payment.application.port.PaymentProviderResolver;
import com.spacefit.payment.application.port.PaymentProvider;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.domain.PaymentTransitionException;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentFailureCode;
import com.spacefit.payment.domain.payment.PaymentMethod;
import com.spacefit.payment.events.PaymentApprovedEvent;
import com.spacefit.payment.events.PaymentCancelledEvent;
import com.spacefit.payment.events.PaymentCreatedEvent;
import com.spacefit.payment.events.PaymentRejectedEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PaymentEventPublicationTest {
	private static final Instant NOW = Instant.parse("2026-09-13T12:00:00Z");
	private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
	private final PaymentRepository payments = mock(PaymentRepository.class);
	private final PaymentEventPublisher events = mock(PaymentEventPublisher.class);
	private final PaymentProvider fakeProvider = mock(PaymentProvider.class);
	private final com.spacefit.payment.application.port.AttemptInstructionStore instructions =
			mock(com.spacefit.payment.application.port.AttemptInstructionStore.class);
	private final com.spacefit.messaging.BusinessMessagePublisher messages =
			mock(com.spacefit.messaging.BusinessMessagePublisher.class);
	private final UUID paymentId = UUID.randomUUID();
	private final UUID referenceId = UUID.randomUUID();
	private final UUID correlationId = UUID.randomUUID();

	@Test
	void publishesCreatedOnlyForTheFirstReferenceCreation() {
		Payment payment = payment();
		when(payments.findByReference(PaymentReferenceType.ORDER, referenceId))
				.thenReturn(Optional.empty(), Optional.of(payment));
		when(payments.save(any(Payment.class))).thenAnswer(call -> call.getArgument(0));
		PaymentApplicationService service = new PaymentApplicationService(payments,
				(PaymentProviderResolver) type -> PaymentProviderType.FAKE,
				(PaymentIdGenerator) () -> paymentId, events, fakeProvider, instructions, messages, clock);
		CreatePendingPaymentCommand command = new CreatePendingPaymentCommand(PaymentReferenceType.ORDER,
				referenceId, new BigDecimal("25.00"), correlationId);

		service.createPending(command);
		service.createPending(command);

		ArgumentCaptor<PaymentCreatedEvent> created = ArgumentCaptor.forClass(PaymentCreatedEvent.class);
		verify(events, times(1)).publish(created.capture());
		assertEquals(paymentId, created.getValue().paymentId());
		assertEquals(correlationId, created.getValue().correlationId());
		assertEquals(PaymentCreatedEvent.EVENT_TYPE, created.getValue().eventType());
		assertEquals(1, created.getValue().version());
		assertEquals(NOW, created.getValue().occurredAt());
	}

	@Test
	void publishesApprovedOnceForIdenticalAttemptResult() {
		Payment payment = payment();
		UUID attemptId = UUID.randomUUID();
		payment.queueAttempt(attemptId, UUID.randomUUID(), PaymentMethod.FAKE, NOW);
		payment.startAttemptProcessing(attemptId, NOW);
		when(payments.findByIdForUpdate(paymentId)).thenReturn(Optional.of(payment));
		PaymentResultApplicationService service = new PaymentResultApplicationService(payments, events, clock);

		service.approveAttempt(paymentId, attemptId, null, "fake-123", correlationId);
		service.approveAttempt(paymentId, attemptId, null, "fake-123", correlationId);

		ArgumentCaptor<PaymentApprovedEvent> approved = ArgumentCaptor.forClass(PaymentApprovedEvent.class);
		verify(events, times(1)).publish(approved.capture());
		verify(payments, times(1)).save(payment);
		assertEquals("fake-123", approved.getValue().externalPaymentId());
		assertEquals(paymentId, approved.getValue().paymentId());
		assertEquals(correlationId, approved.getValue().correlationId());
		assertEquals(1, approved.getValue().version());
		assertThrows(PaymentTransitionException.class,
				() -> service.approveAttempt(paymentId, attemptId, null, "different", correlationId));
		verifyNoMoreInteractions(events);
	}

	@Test
	void publishesTerminalRejectionOnceButNotAnAttemptRejection() {
		Payment payment = payment();
		UUID attemptId = UUID.randomUUID();
		payment.queueAttempt(attemptId, UUID.randomUUID(), PaymentMethod.FAKE, NOW);
		payment.startAttemptProcessing(attemptId, NOW);
		payment.rejectAttempt(attemptId, PaymentFailureCode.DECLINED, null, "fake-456", NOW);
		verifyNoInteractions(events);
		when(payments.findByIdForUpdate(paymentId)).thenReturn(Optional.of(payment));
		PaymentResultApplicationService service = new PaymentResultApplicationService(payments, events, clock);

		service.rejectPayment(paymentId, PaymentFailureCode.DECLINED, correlationId);
		service.rejectPayment(paymentId, PaymentFailureCode.DECLINED, correlationId);

		ArgumentCaptor<PaymentRejectedEvent> rejected = ArgumentCaptor.forClass(PaymentRejectedEvent.class);
		verify(events, times(1)).publish(rejected.capture());
		verify(payments, times(1)).save(payment);
		assertEquals(PaymentFailureCode.DECLINED, rejected.getValue().reasonCode());
		assertEquals(paymentId, rejected.getValue().paymentId());
		assertEquals(correlationId, rejected.getValue().correlationId());
		assertEquals(1, rejected.getValue().version());
		assertThrows(PaymentTransitionException.class,
				() -> service.rejectPayment(paymentId, PaymentFailureCode.EXPIRED, correlationId));
		verifyNoMoreInteractions(events);
	}

	@Test
	void publishesCancellationOnceAndPreservesCallerCorrelation() {
		Payment payment = payment();
		when(payments.findByIdForUpdate(paymentId)).thenReturn(Optional.of(payment));
		when(payments.save(payment)).thenReturn(payment);
		PaymentApplicationService service = new PaymentApplicationService(payments,
				(PaymentProviderResolver) type -> PaymentProviderType.FAKE,
				(PaymentIdGenerator) () -> paymentId, events, fakeProvider, instructions, messages, clock);

		service.cancelPending(paymentId, referenceId, correlationId);
		service.cancelPending(paymentId, referenceId, correlationId);

		ArgumentCaptor<PaymentCancelledEvent> cancelled = ArgumentCaptor.forClass(PaymentCancelledEvent.class);
		verify(events, times(1)).publish(cancelled.capture());
		verify(payments, times(1)).save(payment);
		assertEquals(paymentId, cancelled.getValue().paymentId());
		assertEquals(correlationId, cancelled.getValue().correlationId());
		assertEquals(PaymentCancelledEvent.EVENT_TYPE, cancelled.getValue().eventType());
		assertEquals(1, cancelled.getValue().version());
		assertEquals(NOW, cancelled.getValue().occurredAt());
	}

	private Payment payment() {
		return Payment.create(paymentId, PaymentReferenceType.ORDER, referenceId,
				PaymentProviderType.FAKE, new BigDecimal("25.00"), NOW);
	}
}
