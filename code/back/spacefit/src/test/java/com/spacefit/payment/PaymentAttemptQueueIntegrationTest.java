package com.spacefit.payment;

import com.spacefit.payment.application.port.AttemptInstructionStore;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.domain.PaymentTransitionException;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentMethod;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"spring.docker.compose.enabled=false",
		"spacefit.messaging.dispatch-interval=1h"})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PaymentAttemptQueueIntegrationTest {
	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_payment_queue_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@DynamicPropertySource
	static void instructionKey(DynamicPropertyRegistry registry) {
		registry.add("spacefit.payment.instruction.key-id", () -> "integration-test-key");
		registry.add("spacefit.payment.instruction.key-base64",
				() -> Base64.getEncoder().encodeToString(new byte[32]));
	}

	@Autowired PaymentApi api;
	@Autowired PaymentRepository payments;
	@Autowired AttemptInstructionStore instructions;
	@Autowired JdbcTemplate jdbc;
	@Autowired PlatformTransactionManager transactionManager;

	@Test
	void queuesFakeOnceAndPublishesOnlyTheAllowlistedOutboxPayload() {
		UUID referenceId = UUID.randomUUID();
		PaymentView payment = api.createPending(new CreatePendingPaymentCommand(PaymentReferenceType.ORDER,
				referenceId, new BigDecimal("20.00"), UUID.randomUUID()));
		UUID requestId = UUID.randomUUID();
		UUID correlationId = UUID.randomUUID();
		QueuePaymentAttemptCommand command = new QueuePaymentAttemptCommand(payment.paymentId(),
				referenceId, requestId, PaymentAttemptMethod.FAKE, null, correlationId);

		PaymentAttemptAcceptedView first = api.queueAttempt(command);
		PaymentAttemptAcceptedView replay = api.queueAttempt(command);

		assertEquals(first, replay);
		assertEquals(PaymentAttemptState.QUEUED, first.status());
		assertEquals("/api/v1/orders/" + referenceId, first.statusUrl());
		assertEquals(1, count("select count(*) from payment.payment_attempt where payment_id = ?", payment.paymentId()));
		assertEquals(1, count("select count(*) from messaging.outbound_message where aggregate_id = ?", first.attemptId()));
		String payload = jdbc.queryForObject("""
				select payload::text from messaging.outbound_message where aggregate_id = ?
				""", String.class, first.attemptId());
		assertNotNull(payload);
		assertTrue(payload.contains(first.attemptId().toString()));
		assertTrue(payload.contains(payment.paymentId().toString()));
		assertFalse(payload.contains(referenceId.toString()));
		assertFalse(payload.contains("clientRequestId"));
		assertFalse(payload.contains("providerInstruction"));
		assertEquals(correlationId, jdbc.queryForObject("""
				select correlation_id from messaging.outbound_message where aggregate_id = ?
				""", UUID.class, first.attemptId()));
		assertEquals(PaymentAttemptMessageTypes.ATTEMPT_REQUESTED, jdbc.queryForObject("""
				select event_type from messaging.outbound_message where aggregate_id = ?
				""", String.class, first.attemptId()));
		assertEquals(1, count("select event_version from messaging.outbound_message where aggregate_id = ?", first.attemptId()));
	}

	@Test
	void queuesMercadoPagoWithEncryptedInstructionAndRollsEverythingBackTogether() {
		Payment payment = remotePayment();
		byte[] token = "ephemeral-card-token".getBytes(StandardCharsets.UTF_8);
		UUID requestId = UUID.randomUUID();
		QueuePaymentAttemptCommand command = new QueuePaymentAttemptCommand(payment.id(),
				payment.referenceId(), requestId, PaymentAttemptMethod.DEBIT_CARD, token, UUID.randomUUID());
		assertFalse(command.toString().contains("ephemeral-card-token"));
		PaymentAttemptAcceptedView queued = api.queueAttempt(command);
		assertArrayEquals(token, instructions.read(queued.attemptId()).orElseThrow());
		byte[] ciphertext = jdbc.queryForObject("""
				select encrypted_payload from payment.attempt_instruction where attempt_id = ?
				""", byte[].class, queued.attemptId());
		assertNotNull(ciphertext);
		assertFalse(new String(ciphertext, StandardCharsets.UTF_8).contains("ephemeral-card-token"));
		String outboxPayload = jdbc.queryForObject("""
				select payload::text from messaging.outbound_message where aggregate_id = ?
				""", String.class, queued.attemptId());
		assertNotNull(outboxPayload);
		assertFalse(outboxPayload.contains("ephemeral-card-token"));
		assertFalse(outboxPayload.contains("providerInstruction"));
		assertEquals(queued, api.queueAttempt(command));
		assertEquals(1, count("select count(*) from messaging.outbound_message where aggregate_id = ?", queued.attemptId()));
		assertThrows(PaymentTransitionException.class, () -> api.queueAttempt(new QueuePaymentAttemptCommand(
				payment.id(), payment.referenceId(), requestId, PaymentAttemptMethod.PIX, token, UUID.randomUUID())));
		assertThrows(PaymentTransitionException.class, () -> api.queueAttempt(new QueuePaymentAttemptCommand(
				payment.id(), payment.referenceId(), UUID.randomUUID(), PaymentAttemptMethod.PIX, token, UUID.randomUUID())));

		Payment rollbackPayment = remotePayment();
		UUID rollbackRequestId = UUID.randomUUID();
		TransactionTemplate transaction = new TransactionTemplate(transactionManager);
		PaymentAttemptAcceptedView rolledBack = transaction.execute(status -> {
			PaymentAttemptAcceptedView view = api.queueAttempt(new QueuePaymentAttemptCommand(rollbackPayment.id(),
					rollbackPayment.referenceId(), rollbackRequestId, PaymentAttemptMethod.CREDIT_CARD,
					token, UUID.randomUUID()));
			status.setRollbackOnly();
			return view;
		});
		assertNotNull(rolledBack);
		assertEquals(0, count("select count(*) from payment.payment_attempt where id = ?", rolledBack.attemptId()));
		assertEquals(0, count("select count(*) from payment.attempt_instruction where attempt_id = ?", rolledBack.attemptId()));
		assertEquals(0, count("select count(*) from messaging.outbound_message where aggregate_id = ?", rolledBack.attemptId()));
	}

	@Test
	void concurrentReplayHasOneAttemptAndOneOutboxMessage() throws Exception {
		Payment payment = remotePayment();
		UUID requestId = UUID.randomUUID();
		QueuePaymentAttemptCommand command = new QueuePaymentAttemptCommand(payment.id(), payment.referenceId(),
				requestId, PaymentAttemptMethod.PIX, new byte[] {1, 2, 3}, UUID.randomUUID());
		CountDownLatch start = new CountDownLatch(1);
		try (var pool = Executors.newFixedThreadPool(2)) {
			var first = pool.submit(() -> { start.await(); return api.queueAttempt(command); });
			var second = pool.submit(() -> { start.await(); return api.queueAttempt(command); });
			start.countDown();
			PaymentAttemptAcceptedView left = first.get(10, TimeUnit.SECONDS);
			PaymentAttemptAcceptedView right = second.get(10, TimeUnit.SECONDS);
			assertEquals(left, right);
			assertEquals(1, count("select count(*) from payment.payment_attempt where payment_id = ?", payment.id()));
			assertEquals(1, count("select count(*) from messaging.outbound_message where aggregate_id = ?", left.attemptId()));
		}
	}

	private Payment remotePayment() {
		return payments.save(Payment.create(UUID.randomUUID(), PaymentReferenceType.ORDER,
				UUID.randomUUID(), PaymentProviderType.MERCADO_PAGO,
				new BigDecimal("20.00"), Instant.now().minusSeconds(1)));
	}

	private int count(String sql, UUID id) {
		return jdbc.queryForObject(sql, Integer.class, id);
	}
}
