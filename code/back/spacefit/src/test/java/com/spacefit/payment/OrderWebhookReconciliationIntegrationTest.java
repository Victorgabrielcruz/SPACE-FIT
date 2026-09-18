package com.spacefit.payment;

import com.spacefit.payment.application.ReconcileMercadoPagoOrderWebhooks;
import com.spacefit.payment.application.PaymentProviderTemporaryException;
import com.spacefit.payment.application.port.OrderWebhookInbox;
import com.spacefit.payment.application.port.PaymentEventPublisher;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.application.port.ProviderOrderSnapshot;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.domain.payment.PaymentMethod;
import com.spacefit.payment.events.PaymentApprovedEvent;
import com.spacefit.payment.infrastructure.provider.mercadopago.MercadoPagoOrderLookupClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"spring.docker.compose.enabled=false",
		"spacefit.messaging.dispatch-interval=1h",
		"spacefit.payment.webhook-reconcile-interval-ms=3600000",
		"spacefit.payment.mercado-pago.access-token=APP_USR-test-only"})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class OrderWebhookReconciliationIntegrationTest {
	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_order_webhook_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@DynamicPropertySource
	static void instructionKey(DynamicPropertyRegistry registry) {
		registry.add("spacefit.payment.instruction.key-id", () -> "webhook-integration-test-key");
		registry.add("spacefit.payment.instruction.key-base64",
				() -> Base64.getEncoder().encodeToString(new byte[32]));
	}

	@Autowired PaymentRepository payments;
	@Autowired OrderWebhookInbox inbox;
	@Autowired ReconcileMercadoPagoOrderWebhooks worker;
	@Autowired JdbcTemplate jdbc;
	@MockitoBean MercadoPagoOrderLookupClient orders;
	@MockitoBean PaymentEventPublisher events;

	@Test
	void duplicateNotificationsApproveExactlyOnceAfterProviderLookup() {
		Payment payment = pending();
		UUID attemptId = payment.attempts().getFirst().id();
		String orderId = payment.attempts().getFirst().externalOrderId();
		ProviderOrderSnapshot snapshot = approved(orderId, attemptId);
		when(orders.get(orderId)).thenReturn(snapshot);
		inbox.receive("request-1", orderId, "1742505638683");
		inbox.receive("request-1", orderId, "1742505638683");
		worker.processPending();
		assertEquals(PaymentStatus.APPROVED, payments.findById(payment.id()).orElseThrow().status());
		assertEquals(PaymentAttemptStatus.APPROVED,
				payments.findById(payment.id()).orElseThrow().attempts().getFirst().status());
		inbox.receive("request-2", orderId, "1742505638684");
		worker.processPending();
		verify(events, times(1)).publish(any(PaymentApprovedEvent.class));
		assertEquals(2, jdbc.queryForObject("""
				select count(*) from payment.order_webhook_inbox
				where external_order_id = ? and processed_at is not null
				""", Integer.class, orderId));
	}

	@Test
	void providerFailureKeepsNotificationForRetryWithoutChangingPayment() {
		Payment payment = pending();
		String orderId = payment.attempts().getFirst().externalOrderId();
		when(orders.get(orderId)).thenThrow(new PaymentProviderTemporaryException());
		inbox.receive("request-failed", orderId, "1742505638683");
		worker.processPending();
		assertEquals(PaymentStatus.PENDING, payments.findById(payment.id()).orElseThrow().status());
		assertEquals(1, jdbc.queryForObject("""
				select attempts from payment.order_webhook_inbox
				where request_id = 'request-failed' and processed_at is null
				""", Integer.class));
		verifyNoInteractions(events);
		reset(orders);
		when(orders.get(orderId)).thenReturn(approved(orderId, payment.attempts().getFirst().id()));
		jdbc.update("""
				update payment.order_webhook_inbox set next_attempt_at = now()
				where request_id = 'request-failed'
				""");
		worker.processPending();
		assertEquals(PaymentStatus.APPROVED, payments.findById(payment.id()).orElseThrow().status());
		assertEquals(1, jdbc.queryForObject("""
				select count(*) from payment.order_webhook_inbox
				where request_id = 'request-failed' and processed_at is not null and attempts = 2
				""", Integer.class));
		verify(events, times(1)).publish(any(PaymentApprovedEvent.class));
	}

	private Payment pending() {
		Instant createdAt = Instant.now().minusSeconds(10);
		Payment payment = Payment.create(UUID.randomUUID(), PaymentReferenceType.ORDER,
				UUID.randomUUID(), PaymentProviderType.MERCADO_PAGO,
				new BigDecimal("50.00"), createdAt);
		UUID attemptId = UUID.randomUUID();
		payment.queueAttempt(attemptId, UUID.randomUUID(), PaymentMethod.CREDIT_CARD, createdAt.plusSeconds(1));
		payment.startAttemptProcessing(attemptId, createdAt.plusSeconds(2));
		payment.markAttemptPendingProvider(attemptId, "ORD-" + attemptId, "PAY-123", null,
				createdAt.plusSeconds(3));
		return payments.save(payment);
	}

	private static ProviderOrderSnapshot approved(String orderId, UUID attemptId) {
		return new ProviderOrderSnapshot(orderId, attemptId, new BigDecimal("50.00"),
				"BRL", ProviderOrderSnapshot.Status.APPROVED, "PAY-123", "credit_card");
	}
}
