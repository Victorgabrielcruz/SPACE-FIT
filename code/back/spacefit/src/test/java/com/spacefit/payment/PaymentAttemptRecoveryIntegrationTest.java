package com.spacefit.payment;

import com.spacefit.payment.application.ProcessQueuedPaymentAttempt;
import com.spacefit.payment.application.RecoverMercadoPagoAttempts;
import com.spacefit.payment.application.port.PaymentEventPublisher;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.application.port.ProviderOrderSnapshot;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.domain.payment.PaymentFailureCode;
import com.spacefit.payment.domain.payment.PaymentMethod;
import com.spacefit.payment.events.PaymentApprovedEvent;
import com.spacefit.payment.infrastructure.provider.mercadopago.MercadoPagoCardOrderClient;
import com.spacefit.payment.infrastructure.provider.mercadopago.MercadoPagoOrderLookupClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"spring.docker.compose.enabled=false",
		"spacefit.messaging.dispatch-interval=1h",
		"spacefit.payment.attempt-recovery-interval-ms=3600000",
		"spacefit.payment.webhook-reconcile-interval-ms=3600000",
		"spacefit.payment.mercado-pago.access-token=APP_USR-test-only"})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PaymentAttemptRecoveryIntegrationTest {
	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_payment_recovery_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@Autowired PaymentRepository payments;
	@Autowired ProcessQueuedPaymentAttempt processor;
	@Autowired RecoverMercadoPagoAttempts recovery;
	@Autowired JdbcTemplate jdbc;
	@MockitoBean MercadoPagoOrderLookupClient orders;
	@MockitoBean MercadoPagoCardOrderClient cardOrders;
	@MockitoBean PaymentEventPublisher events;

	@Test
	void timeoutAndDlqEquivalentReconcilesApprovedOrderWithoutAnotherPost() {
		Payment payment = attempt(PaymentAttemptStatus.RETRYABLE_ERROR);
		var attempt = payment.attempts().getFirst();
		var payload = new PaymentAttemptRequestedPayload(attempt.id(), payment.id(),
				PaymentProviderType.MERCADO_PAGO, attempt.method(), attempt.createdAt());
		assertTrue(processor.process(payload, UUID.randomUUID()));
		verifyNoInteractions(cardOrders);
		when(orders.findByAttempt(eq(attempt.id()), any(Instant.class)))
				.thenReturn(Optional.of(snapshot("ORD-" + attempt.id(), attempt.id(),
						ProviderOrderSnapshot.Status.APPROVED)));
		recovery.processPending();
		assertEquals(PaymentStatus.APPROVED, payments.findById(payment.id()).orElseThrow().status());
		assertEquals(PaymentAttemptStatus.APPROVED,
				payments.findById(payment.id()).orElseThrow().attempts().getFirst().status());
		verifyNoInteractions(cardOrders);
		verify(events, times(1)).publish(any(PaymentApprovedEvent.class));
		recovery.processPending();
		verify(events, times(1)).publish(any(PaymentApprovedEvent.class));
	}

	@Test
	void providerExpirationClosesAttemptOnlyAfterAuthenticatedOrderLookup() {
		Payment payment = attempt(PaymentAttemptStatus.PENDING_PROVIDER);
		var attempt = payment.attempts().getFirst();
		when(orders.get(attempt.externalOrderId()))
				.thenReturn(snapshot(attempt.externalOrderId(), attempt.id(), ProviderOrderSnapshot.Status.EXPIRED));
		recovery.processPending();
		var result = payments.findById(payment.id()).orElseThrow();
		assertEquals(PaymentStatus.PENDING, result.status());
		assertEquals(PaymentAttemptStatus.REJECTED, result.attempts().getFirst().status());
		assertEquals(PaymentFailureCode.EXPIRED, result.attempts().getFirst().failureCode());
		verifyNoInteractions(cardOrders, events);
	}

	@Test
	void localExpiryDoesNotOverrideProviderPendingStatus() {
		Payment payment = attempt(PaymentAttemptStatus.PENDING_PROVIDER);
		var attempt = payment.attempts().getFirst();
		when(orders.get(attempt.externalOrderId()))
				.thenReturn(snapshot(attempt.externalOrderId(), attempt.id(), ProviderOrderSnapshot.Status.PENDING));
		recovery.processPending();
		var result = payments.findById(payment.id()).orElseThrow();
		assertEquals(PaymentStatus.PENDING, result.status());
		assertEquals(PaymentAttemptStatus.PENDING_PROVIDER, result.attempts().getFirst().status());
		verifyNoInteractions(cardOrders, events);
	}

	@Test
	void emptySearchKeepsAmbiguousAttemptForLaterReview() {
		Payment payment = attempt(PaymentAttemptStatus.RETRYABLE_ERROR);
		var attempt = payment.attempts().getFirst();
		when(orders.findByAttempt(eq(attempt.id()), any(Instant.class))).thenReturn(Optional.empty());
		recovery.processPending();
		assertEquals(PaymentAttemptStatus.RETRYABLE_ERROR,
				payments.findById(payment.id()).orElseThrow().attempts().getFirst().status());
		assertEquals(1, jdbc.queryForObject("select recovery_attempts from payment.payment_attempt where id = ?",
				Integer.class, attempt.id()));
		verifyNoInteractions(cardOrders, events);
	}

	@Test
	void missingInstructionBeforeFirstPostExpiresAttemptWithoutCharging() {
		Instant created = Instant.now().minusSeconds(600);
		Payment payment = Payment.create(UUID.randomUUID(), PaymentReferenceType.ORDER,
				UUID.randomUUID(), PaymentProviderType.MERCADO_PAGO, new BigDecimal("50.00"), created);
		UUID id = UUID.randomUUID();
		payment.queueAttempt(id, UUID.randomUUID(), PaymentMethod.CREDIT_CARD, created.plusSeconds(1));
		payment = payments.save(payment);
		recovery.processPending();
		var result = payments.findById(payment.id()).orElseThrow();
		assertEquals(PaymentAttemptStatus.REJECTED, result.attempts().getFirst().status());
		assertEquals(PaymentFailureCode.EXPIRED, result.attempts().getFirst().failureCode());
		verifyNoInteractions(cardOrders, events, orders);
	}

	private Payment attempt(PaymentAttemptStatus status) {
		Instant created = Instant.now().minusSeconds(600);
		Payment payment = Payment.create(UUID.randomUUID(), PaymentReferenceType.ORDER,
				UUID.randomUUID(), PaymentProviderType.MERCADO_PAGO, new BigDecimal("50.00"), created);
		UUID id = UUID.randomUUID();
		payment.queueAttempt(id, UUID.randomUUID(), PaymentMethod.CREDIT_CARD, created.plusSeconds(1));
		payment.startAttemptProcessing(id, created.plusSeconds(2));
		if (status == PaymentAttemptStatus.RETRYABLE_ERROR) {
			payment.markAttemptRetryableError(id, created.plusSeconds(3));
		} else {
			payment.markAttemptPendingProvider(id, "ORD-" + id, null,
					created.plusSeconds(300), created.plusSeconds(3));
		}
		return payments.save(payment);
	}

	private static ProviderOrderSnapshot snapshot(String orderId, UUID attemptId,
			ProviderOrderSnapshot.Status status) {
		return new ProviderOrderSnapshot(orderId, attemptId, new BigDecimal("50.00"),
				"BRL", status, status == ProviderOrderSnapshot.Status.APPROVED ? "PAY-123" : null,
				"credit_card");
	}
}
