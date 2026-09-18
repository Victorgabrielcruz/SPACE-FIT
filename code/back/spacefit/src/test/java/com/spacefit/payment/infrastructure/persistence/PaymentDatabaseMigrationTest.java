package com.spacefit.payment.infrastructure.persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers(disabledWithoutDocker = true)
class PaymentDatabaseMigrationTest {

	@Container
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_payment_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	static JdbcTemplate jdbc;

	@BeforeAll
	static void migrate() throws IOException {
		DriverManagerDataSource dataSource = new DriverManagerDataSource(
				POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
		Properties application = new Properties();
		try (InputStream config = PaymentDatabaseMigrationTest.class.getClassLoader()
				.getResourceAsStream("application.properties")) {
			if (config == null) throw new IllegalStateException("application.properties is missing");
			application.load(config);
		}
		Flyway.configure().dataSource(dataSource)
				.locations(application.getProperty("spring.flyway.locations").split(","))
				.load().migrate();
		jdbc = new JdbcTemplate(dataSource);
	}

	@Test
	void createsPaymentOwnedSchemaAndWebhookInbox() {
		assertEquals(6, jdbc.queryForObject("""
				select count(*) from public.flyway_schema_history
				where success = true and description like 'payment %'
				""", Integer.class));
		assertEquals(5, jdbc.queryForObject("""
				select count(*) from information_schema.tables
				where table_schema = 'payment' and table_name in
					('payment', 'payment_attempt', 'attempt_instruction', 'pix_instruction', 'order_webhook_inbox')
				""", Integer.class));
	}

	@Test
	void deduplicatesWebhookRequestsWithoutStoringProviderPayload() {
		JdbcOrderWebhookInbox inbox = new JdbcOrderWebhookInbox(jdbc);
		inbox.receive("request-1", "ORD123", "1742505638683");
		inbox.receive("request-1", "ORD123", "1742505638683");
		assertEquals(1, jdbc.queryForObject("""
				select count(*) from payment.order_webhook_inbox where request_id = 'request-1'
				""", Integer.class));
		var claimed = inbox.claim(10);
		assertEquals(1, claimed.size());
		assertEquals("ORD123", claimed.getFirst().externalOrderId());
		assertEquals(1, claimed.getFirst().attempts());
		assertEquals(0, inbox.claim(10).size());
		inbox.retry(claimed.getFirst(), 60);
		assertEquals(0, inbox.claim(10).size());
		jdbc.update("update payment.order_webhook_inbox set next_attempt_at = now() where request_id = 'request-1'");
		var retried = inbox.claim(10);
		assertEquals(2, retried.getFirst().attempts());
		inbox.complete(claimed.getFirst());
		assertEquals(1, jdbc.queryForObject("""
				select count(*) from payment.order_webhook_inbox
				where request_id = 'request-1' and processed_at is null
				""", Integer.class));
		inbox.complete(retried.getFirst());
		assertEquals(0, inbox.claim(10).size());
	}

	@Test
	void protectsReferenceAmountCurrencyStatusAndVersion() {
		UUID reference = UUID.randomUUID();
		insertPayment(UUID.randomUUID(), "ORDER", reference, "FAKE", "PENDING", "10.00", "BRL", null);
		assertThrows(DataAccessException.class, () -> insertPayment(UUID.randomUUID(),
				"ORDER", reference, "FAKE", "PENDING", "10.00", "BRL", null));
		insertPayment(UUID.randomUUID(), "COUNTER_SALE", reference, "FAKE", "PENDING", "10.00", "BRL", null);
		assertThrows(DataAccessException.class, () -> insertPayment(UUID.randomUUID(),
				"ORDER", UUID.randomUUID(), "FAKE", "PENDING", "0.00", "BRL", null));
		assertThrows(DataAccessException.class, () -> insertPayment(UUID.randomUUID(),
				"ORDER", UUID.randomUUID(), "FAKE", "PENDING", "10.00", "USD", null));
		assertThrows(DataAccessException.class, () -> insertPayment(UUID.randomUUID(),
				"ORDER", UUID.randomUUID(), "FAKE", "REJECTED", "10.00", "BRL", null));
		assertThrows(DataAccessException.class, () -> jdbc.update("""
				insert into payment.payment
				(id, reference_type, reference_id, provider, status, amount, currency, created_at, updated_at, version)
				values (?, 'ORDER', ?, 'FAKE', 'PENDING', 10.00, 'BRL', now(), now(), -1)
				""", UUID.randomUUID(), UUID.randomUUID()));
	}

	@Test
	void enforcesAttemptOwnershipClientDedupAndOneActiveAttempt() {
		UUID paymentId = UUID.randomUUID();
		insertPayment(paymentId, "ORDER", UUID.randomUUID(), "MERCADO_PAGO", "PENDING", "10.00", "BRL", null);
		UUID requestId = UUID.randomUUID();
		UUID firstId = UUID.randomUUID();
		insertAttempt(firstId, paymentId, requestId, "CREDIT_CARD", "QUEUED", null, null);
		assertThrows(DataAccessException.class, () -> insertAttempt(UUID.randomUUID(), paymentId,
				requestId, "CREDIT_CARD", "QUEUED", null, null));
		assertThrows(DataAccessException.class, () -> insertAttempt(UUID.randomUUID(), paymentId,
				UUID.randomUUID(), "PIX", "QUEUED", null, null));
		assertThrows(DataAccessException.class, () -> insertAttempt(UUID.randomUUID(), UUID.randomUUID(),
				UUID.randomUUID(), "PIX", "QUEUED", null, null));

		jdbc.update("""
				update payment.payment_attempt set status = 'REJECTED', failure_code = 'DECLINED', updated_at = now()
				where id = ?
				""", firstId);
		insertAttempt(UUID.randomUUID(), paymentId, UUID.randomUUID(), "DEBIT_CARD", "QUEUED", null, null);
	}

	@Test
	void externalOrderIdIsUniqueAcrossPaymentsAndAttemptChecksMatchDomain() {
		UUID firstPayment = UUID.randomUUID();
		UUID secondPayment = UUID.randomUUID();
		insertPayment(firstPayment, "ORDER", UUID.randomUUID(), "MERCADO_PAGO", "PENDING", "10.00", "BRL", null);
		insertPayment(secondPayment, "ORDER", UUID.randomUUID(), "MERCADO_PAGO", "PENDING", "10.00", "BRL", null);
		insertAttempt(UUID.randomUUID(), firstPayment, UUID.randomUUID(),
				"DEBIT_CARD", "REJECTED", "order-1", "DECLINED");
		assertThrows(DataAccessException.class, () -> insertAttempt(UUID.randomUUID(), secondPayment,
				UUID.randomUUID(), "PIX", "REJECTED", "order-1", "DECLINED"));
		assertThrows(DataAccessException.class, () -> insertAttempt(UUID.randomUUID(), secondPayment,
				UUID.randomUUID(), "DEBIT_CARD", "REJECTED", " ", "DECLINED"));
		assertThrows(DataAccessException.class, () -> insertAttempt(UUID.randomUUID(), secondPayment,
				UUID.randomUUID(), "DEBIT_CARD", "REJECTED", null, null));
	}

	@Test
	void storesOnlyBoundedEncryptedInstructionsAndDeletesThemWithAttempt() {
		UUID paymentId = UUID.randomUUID();
		UUID attemptId = UUID.randomUUID();
		insertPayment(paymentId, "ORDER", UUID.randomUUID(), "MERCADO_PAGO", "PENDING", "10.00", "BRL", null);
		insertAttempt(attemptId, paymentId, UUID.randomUUID(), "DEBIT_CARD", "QUEUED", null, null);
		jdbc.update("""
				insert into payment.attempt_instruction
				(attempt_id, encrypted_payload, nonce, key_id, created_at, expires_at)
				values (?, ?, ?, 'key-1', now(), now() + interval '5 minutes')
				""", attemptId, new byte[17], new byte[12]);
		assertThrows(DataAccessException.class, () -> jdbc.update("""
				update payment.attempt_instruction set nonce = ? where attempt_id = ?
				""", new byte[8], attemptId));
		jdbc.update("delete from payment.payment_attempt where id = ?", attemptId);
		assertEquals(0, jdbc.queryForObject("""
				select count(*) from payment.attempt_instruction where attempt_id = ?
				""", Integer.class, attemptId));
	}

	private static void insertPayment(UUID id, String referenceType, UUID referenceId,
			String provider, String status, String amount, String currency, String failureCode) {
		jdbc.update("""
				insert into payment.payment
				(id, reference_type, reference_id, provider, status, amount, currency,
				 failure_code, created_at, updated_at, version)
				values (?, ?, ?, ?, ?, cast(? as numeric), ?, ?, now(), now(), 0)
				""", id, referenceType, referenceId, provider, status, amount, currency, failureCode);
	}

	private static void insertAttempt(UUID id, UUID paymentId, UUID clientRequestId,
			String method, String status, String externalOrderId, String failureCode) {
		jdbc.update("""
				insert into payment.payment_attempt
				(id, payment_id, client_request_id, method, status, external_order_id,
				 failure_code, created_at, updated_at, version)
				values (?, ?, ?, ?, ?, ?, ?, now(), now(), 0)
				""", id, paymentId, clientRequestId, method, status, externalOrderId, failureCode);
	}
}
