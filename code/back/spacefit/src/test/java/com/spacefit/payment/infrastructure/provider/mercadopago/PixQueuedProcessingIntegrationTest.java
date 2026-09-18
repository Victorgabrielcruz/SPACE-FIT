package com.spacefit.payment.infrastructure.provider.mercadopago;

import com.spacefit.payment.PaymentApi;
import com.spacefit.payment.PaymentAttemptRequestedPayload;
import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentQueryApi;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.QueuePaymentAttemptCommand;
import com.spacefit.payment.application.ProcessQueuedPaymentAttempt;
import com.spacefit.payment.application.port.AttemptInstructionStore;
import com.spacefit.payment.application.port.PaymentEventPublisher;
import com.spacefit.payment.application.port.PaymentProvider;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.application.port.PixInstructionStore;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.domain.payment.PaymentMethod;
import com.spacefit.payment.infrastructure.config.MercadoPagoProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"spring.docker.compose.enabled=false",
		"spacefit.messaging.dispatch-interval=1h"})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PixQueuedProcessingIntegrationTest {
	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_pix_processing_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@DynamicPropertySource
	static void instructionKey(DynamicPropertyRegistry registry) {
		registry.add("spacefit.payment.instruction.key-id", () -> "pix-integration-test-key");
		registry.add("spacefit.payment.instruction.key-base64",
				() -> Base64.getEncoder().encodeToString(new byte[32]));
	}

	@Autowired PaymentApi api;
	@Autowired PaymentRepository payments;
	@Autowired PaymentQueryApi query;
	@Autowired AttemptInstructionStore instructions;
	@Autowired PixInstructionStore pixInstructions;
	@Autowired PaymentEventPublisher events;
	@Autowired @Qualifier("fakePaymentProvider") PaymentProvider fakeProvider;
	@Autowired ObjectMapper mapper;
	@Autowired Clock clock;
	@Autowired PlatformTransactionManager transactionManager;

	@Test
	void queuedPixPersistsOrderAndOnlyDisplayInstructionsBeforeAcknowledgement() throws Exception {
		AtomicInteger calls = new AtomicInteger();
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/v1/orders", exchange -> {
			calls.incrementAndGet();
			String key = exchange.getRequestHeaders().getFirst("X-Idempotency-Key");
			byte[] response = ("{\"id\":\"ORD-PIX\",\"status\":\"action_required\","
					+ "\"external_reference\":\"" + key + "\",\"total_amount\":\"50.00\","
					+ "\"transactions\":{\"payments\":[{\"id\":\"PAY-PIX\","
					+ "\"amount\":\"50.00\",\"payment_method\":{\"id\":\"pix\","
					+ "\"type\":\"bank_transfer\",\"qr_code\":\"000201BRPIX\","
					+ "\"ticket_url\":\"https://www.mercadopago.com.br/payments/123/ticket\","
					+ "\"secret_extra\":\"never-store-me\"}}]}}")
					.getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(201, response.length);
			try (var output = exchange.getResponseBody()) { output.write(response); }
		});
		server.start();
		try {
			Payment payment = payments.save(Payment.create(UUID.randomUUID(), PaymentReferenceType.ORDER,
					UUID.randomUUID(), PaymentProviderType.MERCADO_PAGO,
					new BigDecimal("50.00"), Instant.now().minusSeconds(1)));
			UUID correlationId = UUID.randomUUID();
			var queued = api.queueAttempt(new QueuePaymentAttemptCommand(payment.id(), payment.referenceId(),
					UUID.randomUUID(), com.spacefit.payment.PaymentAttemptMethod.PIX,
					"{\"payerEmail\":\"buyer@testuser.com\"}".getBytes(StandardCharsets.UTF_8),
					correlationId));
			var attempt = payments.findById(payment.id()).orElseThrow().attempts().getFirst();
			MercadoPagoProperties settings = new MercadoPagoProperties();
			settings.setAccessToken("APP_USR-test-only");
			MercadoPagoPixOrderClient pix = new MercadoPagoPixOrderClient(HttpClient.newHttpClient(),
					mapper, settings, URI.create("http://127.0.0.1:" + server.getAddress().getPort()
							+ "/v1/orders"));
			ProcessQueuedPaymentAttempt processor = new ProcessQueuedPaymentAttempt(payments, events,
					fakeProvider, instructions, null, pix, pixInstructions, clock, transactionManager);
			PaymentAttemptRequestedPayload payload = new PaymentAttemptRequestedPayload(
					queued.attemptId(), payment.id(), PaymentProviderType.MERCADO_PAGO,
					PaymentMethod.PIX, attempt.createdAt());

			assertTrue(processor.process(payload, correlationId));
			Payment processed = payments.findById(payment.id()).orElseThrow();
			var processedAttempt = processed.attempts().getFirst();
			assertEquals(PaymentAttemptStatus.PENDING_PROVIDER, processedAttempt.status());
			assertEquals("ORD-PIX", processedAttempt.externalOrderId());
			assertEquals("PAY-PIX", processedAttempt.externalPaymentId());
			assertTrue(instructions.read(queued.attemptId()).isEmpty());
			var display = query.findPixInstructions(payment.id(), queued.attemptId()).orElseThrow();
			assertEquals("000201BRPIX", display.copyAndPaste());
			assertNull(display.qrCodeBase64());
			assertFalse(display.toString().contains("never-store-me"));
			assertTrue(processor.process(payload, correlationId));
			assertEquals(1, calls.get());
		} finally {
			server.stop(0);
		}
	}
}
