package com.spacefit.payment;

import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.infrastructure.persistence.OutboundMessageRepository;
import com.spacefit.messaging.infrastructure.transport.MessageTransport;
import com.spacefit.payment.application.PaymentProviderTemporaryException;
import com.spacefit.payment.application.ProcessQueuedPaymentAttempt;
import com.spacefit.payment.application.port.PaymentEventPublisher;
import com.spacefit.payment.application.port.PaymentProvider;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.application.port.ProviderPaymentCommand;
import com.spacefit.payment.application.port.ProviderResult;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.domain.payment.PaymentMethod;
import com.spacefit.payment.infrastructure.provider.fake.FakePaymentMode;
import com.spacefit.payment.infrastructure.provider.fake.FakePaymentProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"spring.docker.compose.enabled=false",
		"spacefit.messaging.dispatch-interval=1h",
		"spacefit.payment.fake.mode=FAIL_ONCE_THEN_APPROVE"})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PaymentAttemptLocalHandlerIntegrationTest {
	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_payment_local_handler_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@Autowired PaymentApi api;
	@Autowired PaymentRepository payments;
	@Autowired PaymentEventPublisher events;
	@Autowired OutboundMessageRepository outbox;
	@Autowired MessageTransport localTransport;
	@Autowired ObjectMapper mapper;
	@Autowired JdbcTemplate jdbc;
	@Autowired Clock clock;
	@Autowired PlatformTransactionManager transactionManager;

	@Test
	void localHandlerRetriesTechnicalFailureWithSameAttemptAndProcessesDuplicateOnce() {
		PaymentAttemptAcceptedView accepted = queueFake();
		EventEnvelope envelope = envelope(accepted.attemptId());
		EventEnvelope forged = new EventEnvelope(UUID.randomUUID(), envelope.eventType(),
				envelope.version(), envelope.occurredAt(), envelope.correlationId(),
				UUID.randomUUID(), envelope.payload());
		assertThrows(IllegalArgumentException.class, () -> localTransport.send(forged));
		assertEquals(PaymentAttemptStatus.QUEUED, attemptStatus(accepted));

		assertThrows(PaymentProviderTemporaryException.class, () -> localTransport.send(envelope));
		assertEquals(PaymentAttemptStatus.RETRYABLE_ERROR, attemptStatus(accepted));
		assertEquals(PaymentStatus.PENDING, payments.findById(accepted.paymentId()).orElseThrow().status());
		assertEquals(0, processedCount(envelope.eventId()));

		localTransport.send(envelope);
		assertEquals(PaymentAttemptStatus.APPROVED, attemptStatus(accepted));
		assertEquals(PaymentStatus.APPROVED, payments.findById(accepted.paymentId()).orElseThrow().status());
		assertEquals(1, processedCount(envelope.eventId()));
		long version = payments.findById(accepted.paymentId()).orElseThrow().version();

		localTransport.send(envelope);
		EventEnvelope duplicate = new EventEnvelope(UUID.randomUUID(), envelope.eventType(),
				envelope.version(), envelope.occurredAt(), envelope.correlationId(),
				envelope.aggregateId(), envelope.payload());
		localTransport.send(duplicate);
		assertEquals(version, payments.findById(accepted.paymentId()).orElseThrow().version());
		assertEquals(1, processedCount(duplicate.eventId()));
	}

	@Test
	void commercialRefusalClosesOnlyTheAttemptAndAllowsAnotherRequest() {
		PaymentAttemptAcceptedView accepted = queueFake();
		EventEnvelope envelope = envelope(accepted.attemptId());
		PaymentAttemptRequestedPayload payload = mapper.treeToValue(envelope.payload(),
				PaymentAttemptRequestedPayload.class);
		ProcessQueuedPaymentAttempt rejectingProcessor = new ProcessQueuedPaymentAttempt(payments, events,
				new FakePaymentProvider(FakePaymentMode.ALWAYS_REJECT), clock, transactionManager);

		assertTrue(rejectingProcessor.process(payload, envelope.correlationId()));
		assertEquals(PaymentAttemptStatus.REJECTED, attemptStatus(accepted));
		assertEquals(PaymentStatus.PENDING, payments.findById(accepted.paymentId()).orElseThrow().status());
		assertTrue(rejectingProcessor.process(payload, envelope.correlationId()));
		assertEquals(1, jdbc.queryForObject("""
				select count(*) from payment.payment_attempt where payment_id = ?
				""", Integer.class, accepted.paymentId()));
		PaymentAttemptAcceptedView next = api.queueAttempt(new QueuePaymentAttemptCommand(
				accepted.paymentId(), payments.findById(accepted.paymentId()).orElseThrow().referenceId(),
				UUID.randomUUID(), PaymentAttemptMethod.FAKE, null, UUID.randomUUID()));
		assertNotEquals(accepted.attemptId(), next.attemptId());
		assertEquals(PaymentAttemptStatus.QUEUED, attemptStatus(next));
	}

	@Test
	void callsProviderOutsideTransactionWithAttemptIdAsIdempotencyKey() {
		PaymentAttemptAcceptedView accepted = queueFake();
		EventEnvelope envelope = envelope(accepted.attemptId());
		PaymentAttemptRequestedPayload payload = mapper.treeToValue(envelope.payload(),
				PaymentAttemptRequestedPayload.class);
		PaymentProvider provider = mock(PaymentProvider.class);
		when(provider.process(any(ProviderPaymentCommand.class))).thenAnswer(invocation -> {
			ProviderPaymentCommand command = invocation.getArgument(0);
			assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
			assertEquals(accepted.attemptId(), command.idempotencyKey());
			assertEquals(accepted.paymentId(), command.paymentId());
			return ProviderResult.approved("fake-" + command.idempotencyKey());
		});
		ProcessQueuedPaymentAttempt processor = new ProcessQueuedPaymentAttempt(payments, events,
				provider, clock, transactionManager);

		assertTrue(processor.process(payload, envelope.correlationId()));
		assertEquals(PaymentAttemptStatus.APPROVED, attemptStatus(accepted));
	}

	private PaymentAttemptAcceptedView queueFake() {
		UUID referenceId = UUID.randomUUID();
		PaymentView payment = api.createPending(new CreatePendingPaymentCommand(PaymentReferenceType.ORDER,
				referenceId, new BigDecimal("30.00"), UUID.randomUUID()));
		return api.queueAttempt(new QueuePaymentAttemptCommand(payment.paymentId(), referenceId,
				UUID.randomUUID(), PaymentAttemptMethod.FAKE, null, UUID.randomUUID()));
	}

	private EventEnvelope envelope(UUID attemptId) {
		return outbox.findAll().stream().map(message -> message.envelope(mapper))
				.filter(message -> message.aggregateId().equals(attemptId))
				.findFirst().orElseThrow();
	}

	private PaymentAttemptStatus attemptStatus(PaymentAttemptAcceptedView view) {
		return payments.findById(view.paymentId()).orElseThrow().attempts().stream()
				.filter(attempt -> attempt.id().equals(view.attemptId()))
				.findFirst().orElseThrow().status();
	}

	private int processedCount(UUID eventId) {
		return jdbc.queryForObject("""
				select count(*) from messaging.processed_message where event_id = ?
				""", Integer.class, eventId);
	}
}
