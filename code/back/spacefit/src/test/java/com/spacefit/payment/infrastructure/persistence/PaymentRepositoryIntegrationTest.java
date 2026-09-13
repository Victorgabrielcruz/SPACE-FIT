package com.spacefit.payment.infrastructure.persistence;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.application.port.PaymentAttemptRepository;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.domain.payment.PaymentFailureCode;
import com.spacefit.payment.domain.payment.PaymentMethod;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PaymentRepositoryAdapter.class, PaymentAttemptRepositoryAdapter.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PaymentRepositoryIntegrationTest {
	private static final Instant NOW = Instant.parse("2026-09-13T12:00:00Z");

	@Container
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_payment_repository_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
	}

	@Autowired PaymentRepository payments;
	@Autowired PaymentAttemptRepository attempts;
	@Autowired PlatformTransactionManager transactionManager;

	@Test
	void roundTripsAggregateAndLooksUpAttempts() {
		Payment payment = newPayment(PaymentProviderType.FAKE);
		Payment saved = payments.save(payment);
		assertEquals(0, saved.version());
		assertEquals(payment.id(), payments.findByReference(PaymentReferenceType.ORDER,
				payment.referenceId()).orElseThrow().id());

		UUID attemptId = UUID.randomUUID();
		UUID requestId = UUID.randomUUID();
		Payment pending = payments.findById(payment.id()).orElseThrow();
		pending.queueAttempt(attemptId, requestId, PaymentMethod.FAKE, NOW.plusSeconds(1));
		pending.startAttemptProcessing(attemptId, NOW.plusSeconds(2));
		pending.approveAttempt(attemptId, null, "fake-payment-1", NOW.plusSeconds(3));
		Payment approved = payments.save(pending);

		assertEquals(PaymentStatus.APPROVED, approved.status());
		assertEquals(PaymentAttemptStatus.APPROVED, approved.attempts().getFirst().status());
		assertTrue(approved.version() > saved.version());
		assertEquals(attemptId, attempts.findByClientRequestId(payment.id(), requestId).orElseThrow().id());
		assertEquals(approved.attempts().getFirst().version(), attempts.findById(attemptId).orElseThrow().version());
		assertTrue(attempts.findActiveByPaymentId(payment.id()).isEmpty());
	}

	@Test
	void persistsTerminalAttemptBeforeNextActiveInsert() {
		Payment payment = payments.save(newPayment(PaymentProviderType.MERCADO_PAGO));
		UUID firstId = UUID.randomUUID();
		Payment aggregate = payments.findById(payment.id()).orElseThrow();
		aggregate.queueAttempt(firstId, UUID.randomUUID(), PaymentMethod.CREDIT_CARD, NOW.plusSeconds(1));
		payments.save(aggregate);

		Payment retry = payments.findById(payment.id()).orElseThrow();
		retry.startAttemptProcessing(firstId, NOW.plusSeconds(2));
		retry.rejectAttempt(firstId, PaymentFailureCode.DECLINED,
				"external-order-1", "external-payment-1", NOW.plusSeconds(3));
		UUID secondId = UUID.randomUUID();
		retry.queueAttempt(secondId, UUID.randomUUID(), PaymentMethod.DEBIT_CARD, NOW.plusSeconds(4));
		Payment saved = payments.save(retry);

		assertEquals(2, saved.attempts().size());
		assertEquals(PaymentStatus.PENDING, saved.status());
		assertEquals(secondId, attempts.findActiveByPaymentId(payment.id()).orElseThrow().id());
		assertEquals(firstId, attempts.findByExternalOrderId("external-order-1").orElseThrow().id());
	}

	@Test
	void rejectsStaleAggregateSnapshot() {
		Payment payment = payments.save(newPayment(PaymentProviderType.FAKE));
		Payment first = payments.findById(payment.id()).orElseThrow();
		Payment stale = payments.findById(payment.id()).orElseThrow();
		first.queueAttempt(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.FAKE, NOW.plusSeconds(1));
		payments.save(first);
		stale.queueAttempt(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.FAKE, NOW.plusSeconds(1));
		assertThrows(OptimisticLockingFailureException.class, () -> payments.save(stale));
	}

	@Test
	void incrementsRootVersionWhenOnlyAnAttemptChangesAtSameTimestamp() {
		Payment created = payments.save(newPayment(PaymentProviderType.FAKE));
		Payment stale = payments.findById(created.id()).orElseThrow();
		Payment changed = payments.findById(created.id()).orElseThrow();
		UUID attemptId = UUID.randomUUID();
		changed.queueAttempt(attemptId, UUID.randomUUID(), PaymentMethod.FAKE, NOW);
		Payment withAttempt = payments.save(changed);
		assertTrue(withAttempt.version() > created.version());
		assertEquals(withAttempt.version(), payments.findById(created.id()).orElseThrow().version());
		stale.queueAttempt(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.FAKE, NOW);
		assertThrows(OptimisticLockingFailureException.class, () -> payments.save(stale));
	}

	@Test
	void forUpdateRequiresCallerTransactionAndSerializesWriters() throws Exception {
		Payment payment = payments.save(newPayment(PaymentProviderType.FAKE));
		assertThrows(TransactionException.class, () -> payments.findByIdForUpdate(payment.id()));
		TransactionTemplate transaction = new TransactionTemplate(transactionManager);
		CountDownLatch locked = new CountDownLatch(1);
		CountDownLatch release = new CountDownLatch(1);
		try (var pool = Executors.newFixedThreadPool(2)) {
			var first = pool.submit(() -> transaction.execute(status -> {
				payments.findByIdForUpdate(payment.id()).orElseThrow();
				locked.countDown();
				try {
					if (!release.await(5, TimeUnit.SECONDS)) throw new AssertionError("Timed out holding lock");
				} catch (InterruptedException exception) {
					Thread.currentThread().interrupt();
					throw new AssertionError(exception);
				}
				return true;
			}));
			assertTrue(locked.await(5, TimeUnit.SECONDS));
			var second = pool.submit(() -> transaction.execute(status ->
					payments.findByReferenceForUpdate(PaymentReferenceType.ORDER,
							payment.referenceId()).orElseThrow().id()));
			assertThrows(TimeoutException.class, () -> second.get(250, TimeUnit.MILLISECONDS));
			release.countDown();
			assertTrue(first.get(5, TimeUnit.SECONDS));
			assertEquals(payment.id(), second.get(5, TimeUnit.SECONDS));
		}
	}

	@Test
	void locksAttemptInsideSameTransactionAsPaymentRoot() {
		Payment payment = payments.save(newPayment(PaymentProviderType.FAKE));
		UUID attemptId = UUID.randomUUID();
		Payment aggregate = payments.findById(payment.id()).orElseThrow();
		aggregate.queueAttempt(attemptId, UUID.randomUUID(), PaymentMethod.FAKE, NOW.plusSeconds(1));
		payments.save(aggregate);
		assertThrows(TransactionException.class, () -> attempts.findByIdForUpdate(attemptId));

		TransactionTemplate transaction = new TransactionTemplate(transactionManager);
		UUID lockedId = transaction.execute(status -> {
			payments.findByIdForUpdate(payment.id()).orElseThrow();
			return attempts.findByIdForUpdate(attemptId).orElseThrow().id();
		});
		assertEquals(attemptId, lockedId);
	}

	private static Payment newPayment(PaymentProviderType provider) {
		return Payment.create(UUID.randomUUID(), PaymentReferenceType.ORDER, UUID.randomUUID(),
				provider, new BigDecimal("10.00"), NOW);
	}
}
