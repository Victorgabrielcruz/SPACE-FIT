package com.spacefit.payment.application;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.application.port.PaymentAttemptRepository;
import com.spacefit.payment.application.port.PaymentEventPublisher;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.application.port.ProviderOrderSnapshot;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.domain.payment.PaymentFailureCode;
import com.spacefit.payment.domain.payment.PaymentMethod;
import com.spacefit.payment.events.PaymentApprovedEvent;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MercadoPagoOrderReconciliationTest {
	private static final Instant NOW = Instant.parse("2026-09-13T12:00:00Z");
	private final UUID attemptId = UUID.randomUUID();
	private final UUID correlationId = UUID.randomUUID();
	private final PaymentRepository payments = mock(PaymentRepository.class);
	private final PaymentAttemptRepository attempts = mock(PaymentAttemptRepository.class);
	private final PaymentEventPublisher events = mock(PaymentEventPublisher.class);
	private final Payment payment = Payment.create(UUID.randomUUID(), PaymentReferenceType.ORDER,
			UUID.randomUUID(), PaymentProviderType.MERCADO_PAGO, new BigDecimal("50.00"), NOW);
	private final PaymentResultApplicationService service = new PaymentResultApplicationService(
			payments, attempts, events, Clock.fixed(NOW, ZoneOffset.UTC));

	MercadoPagoOrderReconciliationTest() {
		payment.queueAttempt(attemptId, UUID.randomUUID(), PaymentMethod.CREDIT_CARD, NOW);
		payment.startAttemptProcessing(attemptId, NOW);
		when(attempts.findById(attemptId)).thenAnswer(call -> Optional.of(payment.attempts().getFirst()));
		when(payments.findByIdForUpdate(payment.id())).thenReturn(Optional.of(payment));
		when(payments.save(any(Payment.class))).thenAnswer(call -> call.getArgument(0));
	}

	@Test
	void approvesOnceFromAuthenticatedLookupEvenBeforeWorkerSavesTheOrderId() {
		ProviderOrderSnapshot approved = snapshot(ProviderOrderSnapshot.Status.APPROVED,
				new BigDecimal("50.00"), "credit_card");
		assertTrue(service.reconcileOrder(approved, correlationId));
		assertTrue(service.reconcileOrder(approved, correlationId));
		assertEquals(PaymentStatus.APPROVED, payment.status());
		assertEquals(PaymentAttemptStatus.APPROVED, payment.attempts().getFirst().status());
		verify(events, times(1)).publish(any(PaymentApprovedEvent.class));
		verify(payments, times(1)).save(payment);
		assertTrue(service.reconcileOrder(snapshot(ProviderOrderSnapshot.Status.PENDING,
				new BigDecimal("50.00"), "credit_card"), correlationId));
		assertEquals(PaymentStatus.APPROVED, payment.status());
	}

	@Test
	void rejectsOnlyTheAttemptAndKeepsPaymentAvailableForAnotherMethod() {
		assertTrue(service.reconcileOrder(snapshot(ProviderOrderSnapshot.Status.EXPIRED,
				new BigDecimal("50.00"), "credit_card"), correlationId));
		assertEquals(PaymentStatus.PENDING, payment.status());
		assertEquals(PaymentAttemptStatus.REJECTED, payment.attempts().getFirst().status());
		assertEquals(PaymentFailureCode.EXPIRED, payment.attempts().getFirst().failureCode());
		verifyNoInteractions(events);
	}

	@Test
	void refusesMismatchedAmountOrMethodAndNeverRegressesARejection() {
		assertFalse(service.reconcileOrder(snapshot(ProviderOrderSnapshot.Status.APPROVED,
				new BigDecimal("49.00"), "credit_card"), correlationId));
		assertFalse(service.reconcileOrder(snapshot(ProviderOrderSnapshot.Status.APPROVED,
				new BigDecimal("50.00"), "bank_transfer"), correlationId));
		assertTrue(service.reconcileOrder(snapshot(ProviderOrderSnapshot.Status.REJECTED,
				new BigDecimal("50.00"), "credit_card"), correlationId));
		assertFalse(service.reconcileOrder(snapshot(ProviderOrderSnapshot.Status.APPROVED,
				new BigDecimal("50.00"), "credit_card"), correlationId));
		assertEquals(PaymentStatus.PENDING, payment.status());
		verifyNoInteractions(events);
	}

	@Test
	void attachesPendingOrderAfterAmbiguousProviderError() {
		payment.markAttemptRetryableError(attemptId, NOW);
		assertTrue(service.reconcileOrder(snapshot(ProviderOrderSnapshot.Status.PENDING,
				new BigDecimal("50.00"), "credit_card"), correlationId));
		assertEquals(PaymentAttemptStatus.PENDING_PROVIDER, payment.attempts().getFirst().status());
		assertEquals("ORD-123", payment.attempts().getFirst().externalOrderId());
	}

	@Test
	void cancelsOnlyTheAttemptWhenProviderOrderWasCanceled() {
		assertTrue(service.reconcileOrder(snapshot(ProviderOrderSnapshot.Status.CANCELLED,
				new BigDecimal("50.00"), "credit_card"), correlationId));
		assertEquals(PaymentAttemptStatus.CANCELLED, payment.attempts().getFirst().status());
		assertEquals(PaymentStatus.PENDING, payment.status());
		verifyNoInteractions(events);
	}

	private ProviderOrderSnapshot snapshot(ProviderOrderSnapshot.Status status,
			BigDecimal amount, String method) {
		return new ProviderOrderSnapshot("ORD-123", attemptId, amount, "BRL", status,
				"PAY-123", method);
	}
}
