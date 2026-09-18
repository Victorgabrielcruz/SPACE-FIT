package com.spacefit.payment.domain.payment;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.domain.PaymentTransitionException;
import com.spacefit.payment.domain.PaymentValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PaymentAttemptTest {

	private static final Instant NOW = Instant.parse("2026-09-13T12:00:00Z");

	@Test
	void deduplicatesRequestAndAllowsNewAttemptOnlyAfterTerminalRefusal() {
		Payment payment = payment(PaymentProviderType.MERCADO_PAGO);
		UUID firstId = UUID.randomUUID();
		UUID firstRequest = UUID.randomUUID();
		PaymentAttempt first = payment.queueAttempt(firstId, firstRequest, PaymentMethod.CREDIT_CARD, NOW);
		assertSame(first, payment.queueAttempt(firstId, firstRequest, PaymentMethod.CREDIT_CARD, NOW.plusSeconds(1)));
		assertSame(first, payment.queueAttempt(UUID.randomUUID(), firstRequest, PaymentMethod.CREDIT_CARD, NOW.plusSeconds(1)));
		assertThrows(PaymentTransitionException.class,
				() -> payment.queueAttempt(UUID.randomUUID(), firstRequest, PaymentMethod.PIX, NOW));
		assertThrows(PaymentTransitionException.class,
				() -> payment.queueAttempt(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.PIX, NOW));

		payment.startAttemptProcessing(firstId, NOW.plusSeconds(1));
		payment.rejectAttempt(firstId, PaymentFailureCode.DECLINED, "order-1", "payment-1", NOW.plusSeconds(2));
		assertEquals(PaymentStatus.PENDING, payment.status());
		UUID secondId = UUID.randomUUID();
		PaymentAttempt second = payment.queueAttempt(secondId, UUID.randomUUID(), PaymentMethod.PIX,
				NOW.plusSeconds(3));
		assertEquals(2, payment.attempts().size());
		assertEquals(PaymentAttemptStatus.QUEUED, second.status());
		assertEquals(PaymentAttemptStatus.REJECTED, payment.attempts().getFirst().status());
		assertThrows(UnsupportedOperationException.class, () -> payment.attempts().clear());
	}

	@Test
	void approvedAttemptApprovesPaymentAndReplaysWithoutChangingVersion() {
		Payment payment = payment(PaymentProviderType.MERCADO_PAGO);
		UUID attemptId = UUID.randomUUID();
		UUID requestId = UUID.randomUUID();
		payment.queueAttempt(attemptId, requestId, PaymentMethod.PIX, NOW);
		payment.startAttemptProcessing(attemptId, NOW.plusSeconds(1));
		Instant expiry = NOW.plusSeconds(600);
		PaymentAttempt pending = payment.markAttemptPendingProvider(attemptId, "order-2", null,
				expiry, NOW.plusSeconds(2));
		assertEquals(PaymentAttemptStatus.PENDING_PROVIDER, pending.status());
		PaymentAttempt approved = payment.approveAttempt(attemptId, "order-2", "payment-2",
				NOW.plusSeconds(3));
		assertEquals(PaymentStatus.APPROVED, payment.status());
		assertSame(approved, payment.approveAttempt(attemptId, "order-2", "payment-2", NOW.plusSeconds(4)));
		assertEquals(3, approved.version());
		assertEquals(NOW.plusSeconds(3), payment.updatedAt());
		assertThrows(PaymentTransitionException.class,
				() -> payment.approveAttempt(attemptId, "order-other", "payment-2", NOW.plusSeconds(5)));
		assertThrows(PaymentTransitionException.class,
				() -> payment.queueAttempt(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.PIX, NOW.plusSeconds(5)));
		assertSame(approved, payment.queueAttempt(UUID.randomUUID(), requestId, PaymentMethod.PIX, NOW.plusSeconds(5)));
	}

	@Test
	void retryableTechnicalErrorRequeuesSameAttemptWithoutCreatingAnotherCharge() {
		Payment payment = payment(PaymentProviderType.FAKE);
		UUID attemptId = UUID.randomUUID();
		payment.queueAttempt(attemptId, UUID.randomUUID(), PaymentMethod.FAKE, NOW);
		payment.startAttemptProcessing(attemptId, NOW.plusSeconds(1));
		PaymentAttempt error = payment.markAttemptRetryableError(attemptId, NOW.plusSeconds(2));
		assertEquals(PaymentAttemptStatus.RETRYABLE_ERROR, error.status());
		assertEquals(PaymentStatus.PENDING, payment.status());
		assertSame(error, payment.markAttemptRetryableError(attemptId, NOW.plusSeconds(3)));
		assertThrows(PaymentTransitionException.class,
				() -> payment.queueAttempt(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.FAKE, NOW.plusSeconds(3)));
		PaymentAttempt queued = payment.requeueAttempt(attemptId, NOW.plusSeconds(4));
		assertEquals(PaymentAttemptStatus.QUEUED, queued.status());
		assertEquals(1, payment.attempts().size());
	}

	@Test
	void rejectsWrongMethodAndInconsistentRestoredAttempts() {
		Payment fake = payment(PaymentProviderType.FAKE);
		assertThrows(PaymentValidationException.class,
				() -> fake.queueAttempt(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.CREDIT_CARD, NOW));
		assertThrows(PaymentValidationException.class,
				() -> fake.queueAttempt(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.DEBIT_CARD, NOW));
		Payment mercadoPago = payment(PaymentProviderType.MERCADO_PAGO);
		assertThrows(PaymentValidationException.class,
				() -> mercadoPago.queueAttempt(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.FAKE, NOW));
		PaymentAttempt foreign = PaymentAttempt.queue(UUID.randomUUID(), UUID.randomUUID(),
				UUID.randomUUID(), PaymentMethod.PIX, NOW);
		assertThrows(PaymentValidationException.class, () -> Payment.restore(mercadoPago.id(),
				mercadoPago.referenceType(), mercadoPago.referenceId(), mercadoPago.provider(),
				PaymentStatus.PENDING, mercadoPago.amount(), mercadoPago.currency(), null,
				NOW, NOW, 0, List.of(foreign)));
	}

	@Test
	void supportsDebitCardWithMercadoPagoAndAllowsItAfterCreditRefusal() {
		Payment payment = payment(PaymentProviderType.MERCADO_PAGO);
		UUID creditId = UUID.randomUUID();
		payment.queueAttempt(creditId, UUID.randomUUID(), PaymentMethod.CREDIT_CARD, NOW);
		payment.startAttemptProcessing(creditId, NOW.plusSeconds(1));
		payment.rejectAttempt(creditId, PaymentFailureCode.DECLINED,
				"credit-order", "credit-payment", NOW.plusSeconds(2));

		UUID debitRequestId = UUID.randomUUID();
		PaymentAttempt debit = payment.queueAttempt(UUID.randomUUID(), debitRequestId,
				PaymentMethod.DEBIT_CARD, NOW.plusSeconds(3));
		assertEquals(PaymentMethod.DEBIT_CARD, debit.method());
		assertSame(debit, payment.queueAttempt(UUID.randomUUID(), debitRequestId,
				PaymentMethod.DEBIT_CARD, NOW.plusSeconds(4)));
		assertThrows(PaymentTransitionException.class,
				() -> payment.queueAttempt(UUID.randomUUID(), debitRequestId,
						PaymentMethod.CREDIT_CARD, NOW.plusSeconds(4)));
		assertEquals(PaymentStatus.PENDING, payment.status());
	}

	@Test
	void validatesAttemptTransitionsMetadataAndTimestamps() {
		UUID paymentId = UUID.randomUUID();
		PaymentAttempt queued = PaymentAttempt.queue(UUID.randomUUID(), paymentId,
				UUID.randomUUID(), PaymentMethod.PIX, NOW);
		assertThrows(PaymentTransitionException.class,
				() -> queued.approve("order-1", "payment-1", NOW.plusSeconds(1)));
		PaymentAttempt processing = queued.startProcessing(NOW.plusSeconds(1));
		assertThrows(PaymentValidationException.class,
				() -> processing.approve(" ", "payment-1", NOW.plusSeconds(2)));
		assertThrows(PaymentValidationException.class,
				() -> processing.approve("order-1", "payment-1", NOW));
		PaymentAttempt rejected = processing.reject(PaymentFailureCode.DECLINED,
				"order-1", "payment-1", NOW.plusSeconds(2));
		assertSame(rejected, rejected.reject(PaymentFailureCode.DECLINED,
				"order-1", "payment-1", NOW.plusSeconds(3)));
		assertThrows(PaymentTransitionException.class,
				() -> rejected.reject(PaymentFailureCode.FRAUD_REJECTED,
						"order-1", "payment-1", NOW.plusSeconds(3)));
		assertThrows(PaymentTransitionException.class,
				() -> rejected.approve("order-1", "payment-1", NOW.plusSeconds(3)));
		assertThrows(PaymentValidationException.class, () -> PaymentAttempt.restore(
				queued.id(), paymentId, queued.clientRequestId(), PaymentMethod.PIX,
				PaymentAttemptStatus.REJECTED, null, null, null, null, NOW, NOW, 0));
	}

	@Test
	void preservesKnownProviderIdsAndBlocksClosingPaymentAfterProcessingStarts() {
		Payment payment = payment(PaymentProviderType.MERCADO_PAGO);
		UUID attemptId = UUID.randomUUID();
		payment.queueAttempt(attemptId, UUID.randomUUID(), PaymentMethod.PIX, NOW);
		assertThrows(PaymentTransitionException.class,
				() -> payment.reject(PaymentFailureCode.EXPIRED, NOW.plusSeconds(1)));
		payment.startAttemptProcessing(attemptId, NOW.plusSeconds(1));
		assertThrows(PaymentTransitionException.class,
				() -> payment.cancelPending(NOW.plusSeconds(2)));
		payment.markAttemptPendingProvider(attemptId, "order-original", null, null, NOW.plusSeconds(2));
		assertThrows(PaymentTransitionException.class, () -> payment.approveAttempt(attemptId,
				"order-different", "payment-1", NOW.plusSeconds(3)));
		assertEquals(PaymentStatus.PENDING, payment.status());
		assertEquals(PaymentAttemptStatus.PENDING_PROVIDER, payment.attempts().getFirst().status());
	}

	@Test
	void cancelsQueuedAttemptWithPaymentButNeverCancelsAmbiguousTechnicalError() {
		Payment queued = payment(PaymentProviderType.MERCADO_PAGO);
		UUID requestId = UUID.randomUUID();
		UUID attemptId = UUID.randomUUID();
		queued.queueAttempt(attemptId, requestId, PaymentMethod.PIX, NOW);
		assertTrue(queued.cancelPending(NOW.plusSeconds(1)));
		assertEquals(PaymentAttemptStatus.CANCELLED, queued.attempts().getFirst().status());
		assertFalse(queued.cancelPending(NOW.plusSeconds(2)));
		assertSame(queued.attempts().getFirst(), queued.queueAttempt(UUID.randomUUID(), requestId,
				PaymentMethod.PIX, NOW.plusSeconds(2)));
		assertThrows(PaymentTransitionException.class, () -> queued.queueAttempt(UUID.randomUUID(),
				UUID.randomUUID(), PaymentMethod.PIX, NOW.plusSeconds(2)));

		Payment uncertain = payment(PaymentProviderType.MERCADO_PAGO);
		UUID uncertainAttemptId = UUID.randomUUID();
		uncertain.queueAttempt(uncertainAttemptId, UUID.randomUUID(), PaymentMethod.PIX, NOW);
		uncertain.startAttemptProcessing(uncertainAttemptId, NOW.plusSeconds(1));
		uncertain.markAttemptRetryableError(uncertainAttemptId, NOW.plusSeconds(2));
		assertThrows(PaymentTransitionException.class,
				() -> uncertain.cancelAttempt(uncertainAttemptId, NOW.plusSeconds(3)));
		assertThrows(PaymentTransitionException.class,
				() -> uncertain.cancelPending(NOW.plusSeconds(3)));
		assertEquals(PaymentStatus.PENDING, uncertain.status());
		assertEquals(PaymentAttemptStatus.RETRYABLE_ERROR, uncertain.attempts().getFirst().status());
		uncertain.requeueAttempt(uncertainAttemptId, NOW.plusSeconds(4));
		assertEquals(PaymentAttemptStatus.QUEUED, uncertain.attempts().getFirst().status());
		assertThrows(PaymentTransitionException.class,
				() -> uncertain.cancelAttempt(uncertainAttemptId, NOW.plusSeconds(5)));
		assertThrows(PaymentTransitionException.class,
				() -> uncertain.cancelPending(NOW.plusSeconds(5)));
	}

	@Test
	void terminalPaymentNeverReopensButRejectedAttemptCanBeRetried() {
		Payment payment = payment(PaymentProviderType.MERCADO_PAGO);
		UUID firstId = UUID.randomUUID();
		UUID firstRequestId = UUID.randomUUID();
		payment.queueAttempt(firstId, firstRequestId, PaymentMethod.CREDIT_CARD, NOW);
		payment.startAttemptProcessing(firstId, NOW.plusSeconds(1));
		payment.rejectAttempt(firstId, PaymentFailureCode.DECLINED, null, null, NOW.plusSeconds(2));
		assertEquals(PaymentAttemptStatus.QUEUED, payment.queueAttempt(UUID.randomUUID(),
				UUID.randomUUID(), PaymentMethod.DEBIT_CARD, NOW.plusSeconds(3)).status());
		UUID secondId = payment.attempts().getLast().id();
		payment.cancelAttempt(secondId, NOW.plusSeconds(4));
		payment.reject(PaymentFailureCode.EXPIRED, NOW.plusSeconds(5));
		assertSame(payment.attempts().getFirst(), payment.queueAttempt(UUID.randomUUID(),
				firstRequestId, PaymentMethod.CREDIT_CARD, NOW.plusSeconds(6)));
		assertThrows(PaymentTransitionException.class, () -> payment.queueAttempt(UUID.randomUUID(),
				UUID.randomUUID(), PaymentMethod.PIX, NOW.plusSeconds(6)));
	}

	private static Payment payment(PaymentProviderType provider) {
		return Payment.create(UUID.randomUUID(), PaymentReferenceType.ORDER,
				UUID.randomUUID(), provider, new BigDecimal("10.00"), NOW);
	}
}
