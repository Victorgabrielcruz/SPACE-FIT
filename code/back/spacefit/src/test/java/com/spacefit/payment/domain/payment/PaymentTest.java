package com.spacefit.payment.domain.payment;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.domain.PaymentTransitionException;
import com.spacefit.payment.domain.PaymentValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentTest {

	private static final Instant NOW = Instant.parse("2026-09-12T12:00:00Z");

	@Test
	void createsPendingPaymentWithImmutableReferenceProviderAndBrlAmount() {
		UUID paymentId = UUID.randomUUID();
		UUID orderId = UUID.randomUUID();
		Payment payment = Payment.create(paymentId, PaymentReferenceType.ORDER, orderId,
				PaymentProviderType.FAKE, new BigDecimal("89.9"), NOW);

		assertEquals(paymentId, payment.id());
		assertEquals(PaymentReferenceType.ORDER, payment.referenceType());
		assertEquals(orderId, payment.referenceId());
		assertEquals(PaymentProviderType.FAKE, payment.provider());
		assertEquals(PaymentStatus.PENDING, payment.status());
		assertEquals(new BigDecimal("89.90"), payment.amount());
		assertEquals("BRL", payment.currency());
		assertNull(payment.failureCode());
		assertEquals(NOW, payment.createdAt());
		assertEquals(NOW, payment.updatedAt());
		assertEquals(0, payment.version());
	}

	@Test
	void approvesOnceAndRejectsConflictingTerminalResults() {
		Payment payment = payment();
		Instant approvedAt = NOW.plusSeconds(10);

		assertTrue(payment.approve(approvedAt));
		assertFalse(payment.approve(NOW));
		assertEquals(approvedAt, payment.updatedAt());
		assertEquals(PaymentStatus.APPROVED, payment.status());
		assertThrows(PaymentTransitionException.class,
				() -> payment.reject(PaymentFailureCode.DECLINED, NOW.plusSeconds(11)));
		assertThrows(PaymentTransitionException.class,
				() -> payment.cancelPending(NOW.plusSeconds(11)));
	}

	@Test
	void repeatsSameRejectionButRejectsDifferentReasonOrApproval() {
		Payment payment = payment();
		assertTrue(payment.reject(PaymentFailureCode.DECLINED, NOW.plusSeconds(1)));
		assertFalse(payment.reject(PaymentFailureCode.DECLINED, NOW));
		assertEquals(PaymentFailureCode.DECLINED, payment.failureCode());
		assertThrows(PaymentTransitionException.class,
				() -> payment.reject(PaymentFailureCode.EXPIRED, NOW.plusSeconds(2)));
		assertThrows(PaymentTransitionException.class, () -> payment.approve(NOW.plusSeconds(2)));
		assertEquals(PaymentStatus.REJECTED, payment.status());
	}

	@Test
	void cancelsOnlyPendingPaymentAndReplaysWithoutChangingTimestamp() {
		Payment payment = payment();
		Instant cancelledAt = NOW.plusSeconds(1);
		assertTrue(payment.cancelPending(cancelledAt));
		assertFalse(payment.cancelPending(NOW));
		assertEquals(cancelledAt, payment.updatedAt());
		assertThrows(PaymentTransitionException.class, () -> payment.approve(NOW.plusSeconds(2)));
		assertEquals(PaymentStatus.CANCELLED, payment.status());
	}

	@Test
	void rejectsInvalidAmountsAndTransitionTime() {
		assertThrows(PaymentValidationException.class,
				() -> createWithAmount("0.00"));
		assertThrows(PaymentValidationException.class,
				() -> createWithAmount("-0.01"));
		assertThrows(PaymentValidationException.class,
				() -> createWithAmount("1.001"));
		assertThrows(PaymentValidationException.class,
				() -> createWithAmount("123456789012345678.90"));
		Payment payment = payment();
		assertThrows(PaymentValidationException.class, () -> payment.approve(NOW.minusSeconds(1)));
		assertEquals(PaymentStatus.PENDING, payment.status());
	}

	@Test
	void restoreRejectsInconsistentCurrencyStateVersionAndTimestamps() {
		UUID id = UUID.randomUUID();
		UUID referenceId = UUID.randomUUID();
		assertThrows(PaymentValidationException.class,
				() -> Payment.restore(id, PaymentReferenceType.ORDER, referenceId,
						PaymentProviderType.MERCADO_PAGO, PaymentStatus.PENDING,
						new BigDecimal("10.00"), "USD", null, NOW, NOW, 0));
		assertThrows(PaymentValidationException.class,
				() -> Payment.restore(id, PaymentReferenceType.ORDER, referenceId,
						PaymentProviderType.FAKE, PaymentStatus.REJECTED,
						new BigDecimal("10.00"), "BRL", null, NOW, NOW, 0));
		assertThrows(PaymentValidationException.class,
				() -> Payment.restore(id, PaymentReferenceType.ORDER, referenceId,
						PaymentProviderType.FAKE, PaymentStatus.PENDING,
						new BigDecimal("10.00"), "BRL", null, NOW, NOW, -1));
		assertThrows(PaymentValidationException.class,
				() -> Payment.restore(id, PaymentReferenceType.ORDER, referenceId,
						PaymentProviderType.FAKE, PaymentStatus.PENDING,
						new BigDecimal("10.00"), "BRL", null, NOW, NOW.minusSeconds(1), 0));
	}

	private static Payment payment() {
		return createWithAmount("10.00");
	}

	private static Payment createWithAmount(String amount) {
		return Payment.create(UUID.randomUUID(), PaymentReferenceType.COUNTER_SALE,
				UUID.randomUUID(), PaymentProviderType.FAKE, new BigDecimal(amount), NOW);
	}
}
