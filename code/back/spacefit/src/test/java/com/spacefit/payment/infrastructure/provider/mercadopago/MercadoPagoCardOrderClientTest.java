package com.spacefit.payment.infrastructure.provider.mercadopago;

import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.application.PaymentProviderTemporaryException;
import com.spacefit.payment.application.port.ProviderPaymentCommand;
import com.spacefit.payment.application.port.ProviderResult;
import com.spacefit.payment.application.port.ProviderResultStatus;
import com.spacefit.payment.domain.PaymentValidationException;
import com.spacefit.payment.domain.payment.PaymentMethod;
import com.spacefit.payment.infrastructure.config.MercadoPagoProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class MercadoPagoCardOrderClientTest {
	private final ObjectMapper mapper = new ObjectMapper();
	private final AtomicReference<String> receivedBody = new AtomicReference<>();
	private final AtomicReference<String> receivedKey = new AtomicReference<>();
	private final AtomicReference<String> authorization = new AtomicReference<>();
	private final AtomicInteger calls = new AtomicInteger();
	private HttpServer server;
	private MercadoPagoCardOrderClient client;
	private int responseCode = 201;
	private boolean wrongAmount;

	@BeforeEach
	void setUp() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/v1/orders", exchange -> {
			calls.incrementAndGet();
			receivedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			receivedKey.set(exchange.getRequestHeaders().getFirst("X-Idempotency-Key"));
			authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
			String amount = wrongAmount ? "49.00" : "50.00";
			byte[] response = ("{\"id\":\"ORD-123\",\"external_reference\":\""
					+ receivedKey.get() + "\",\"total_amount\":\"" + amount
					+ "\",\"status\":\"processed\",\"transactions\":{\"payments\":[{"
					+ "\"id\":\"PAY-123\",\"amount\":\"50.00\"}]}}")
					.getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(responseCode, response.length);
			try (var output = exchange.getResponseBody()) { output.write(response); }
		});
		server.start();
		MercadoPagoProperties properties = new MercadoPagoProperties();
		properties.setAccessToken("APP_USR-test-only");
		client = new MercadoPagoCardOrderClient(HttpClient.newHttpClient(), mapper, properties,
				URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/v1/orders"));
	}

	@AfterEach
	void tearDown() {
		server.stop(0);
	}

	@Test
	void createsCreditCardOrderUsingServerAmountAndAttemptId() {
		ProviderPaymentCommand command = command(PaymentMethod.CREDIT_CARD);
		ProviderResult result = client.create(command, instruction());

		assertEquals(ProviderResultStatus.PENDING, result.status());
		assertEquals("ORD-123", result.externalOrderId());
		assertEquals("PAY-123", result.externalPaymentId());
		assertEquals(command.idempotencyKey().toString(), receivedKey.get());
		assertEquals("Bearer APP_USR-test-only", authorization.get());
		JsonNode body = mapper.readTree(receivedBody.get());
		assertEquals("automatic", body.path("processing_mode").asText());
		assertEquals("online", body.path("type").asText());
		assertEquals(command.idempotencyKey().toString(), body.path("external_reference").asText());
		assertEquals("50.00", body.path("total_amount").asText());
		assertEquals("buyer@testuser.com", body.path("payer").path("email").asText());
		JsonNode payment = body.path("transactions").path("payments").get(0);
		assertEquals("50.00", payment.path("amount").asText());
		assertEquals("credit_card", payment.path("payment_method").path("type").asText());
		assertEquals("visa", payment.path("payment_method").path("id").asText());
		assertEquals(2, payment.path("payment_method").path("installments").asInt());
	}

	@Test
	void mapsDebitCardAndKeepsCreatedOrderPendingForReconciliation() {
		ProviderResult result = client.create(command(PaymentMethod.DEBIT_CARD), instruction());
		assertEquals(ProviderResultStatus.PENDING, result.status());
		JsonNode body = mapper.readTree(receivedBody.get());
		assertEquals("debit_card", body.path("transactions").path("payments").get(0)
				.path("payment_method").path("type").asText());
	}

	@Test
	void ambiguousHttpErrorNeverBecomesCommercialRejection() {
		responseCode = 402;
		assertThrows(PaymentProviderTemporaryException.class,
				() -> client.create(command(PaymentMethod.CREDIT_CARD), instruction()));
		assertEquals(1, calls.get());
	}

	@Test
	void mismatchedAmountNeverApprovesOrPersistsTheOrder() {
		wrongAmount = true;
		assertThrows(PaymentProviderTemporaryException.class,
				() -> client.create(command(PaymentMethod.CREDIT_CARD), instruction()));
	}

	@Test
	void rejectsRawCardDataBeforeMakingHttpRequest() {
		byte[] invalid = "{\"token\":\"test-token\",\"paymentMethodId\":\"visa\","
				.concat("\"payerEmail\":\"buyer@testuser.com\",\"installments\":2,")
				.concat("\"pan\":\"4111111111111111\",\"cvv\":\"123\"}")
				.getBytes(StandardCharsets.UTF_8);
		assertThrows(PaymentValidationException.class,
				() -> client.create(command(PaymentMethod.CREDIT_CARD), invalid));
		assertEquals(0, calls.get());
	}

	private static ProviderPaymentCommand command(PaymentMethod method) {
		return new ProviderPaymentCommand(UUID.randomUUID(), UUID.randomUUID(), PaymentReferenceType.ORDER,
				UUID.randomUUID(), new BigDecimal("50.00"), "BRL", UUID.randomUUID(), method);
	}

	private static byte[] instruction() {
		return "{\"token\":\"test-token\",\"paymentMethodId\":\"visa\","
				.concat("\"payerEmail\":\"buyer@testuser.com\",\"installments\":2}")
				.getBytes(StandardCharsets.UTF_8);
	}
}
