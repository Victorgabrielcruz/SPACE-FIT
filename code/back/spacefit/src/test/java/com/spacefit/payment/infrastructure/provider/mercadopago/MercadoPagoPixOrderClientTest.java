package com.spacefit.payment.infrastructure.provider.mercadopago;

import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.application.PaymentProviderTemporaryException;
import com.spacefit.payment.application.port.ProviderPaymentCommand;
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
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class MercadoPagoPixOrderClientTest {
	private static final Instant REQUESTED_AT = Instant.parse("2026-09-13T12:00:00Z");
	private final ObjectMapper mapper = new ObjectMapper();
	private final AtomicReference<String> receivedBody = new AtomicReference<>();
	private final AtomicReference<String> receivedKey = new AtomicReference<>();
	private final AtomicInteger calls = new AtomicInteger();
	private HttpServer server;
	private MercadoPagoPixOrderClient client;
	private boolean includePayment = true;
	private boolean wrongAmount;
	private String ticketUrl = "https://www.mercadopago.com.br/payments/123/ticket";
	private String orderStatus = "action_required";
	private int responseCode = 201;

	@BeforeEach
	void setUp() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/v1/orders", exchange -> {
			calls.incrementAndGet();
			receivedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			receivedKey.set(exchange.getRequestHeaders().getFirst("X-Idempotency-Key"));
			String payments = includePayment ? ",\"transactions\":{\"payments\":[{"
					+ "\"id\":\"PAY-PIX\",\"amount\":\"50.00\",\"payment_method\":{"
					+ "\"id\":\"pix\",\"type\":\"bank_transfer\","
					+ "\"qr_code\":\"000201BRPIX\",\"qr_code_base64\":\"aVZCT1I=\","
					+ "\"ticket_url\":\"" + ticketUrl + "\",\"access_token\":\"must-not-persist\"}}]}"
					: "";
			String amount = wrongAmount ? "49.00" : "50.00";
			byte[] response = ("{\"id\":\"ORD-PIX\",\"status\":\"" + orderStatus
					+ "\",\"external_reference\":\""
					+ receivedKey.get() + "\",\"total_amount\":\"" + amount + "\"" + payments + "}")
					.getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(responseCode, response.length);
			try (var output = exchange.getResponseBody()) { output.write(response); }
		});
		server.start();
		MercadoPagoProperties properties = new MercadoPagoProperties();
		properties.setAccessToken("APP_USR-test-only");
		client = new MercadoPagoPixOrderClient(HttpClient.newHttpClient(), mapper, properties,
				URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/v1/orders"));
	}

	@AfterEach
	void tearDown() {
		server.stop(0);
	}

	@Test
	void createsPixOrderAndReturnsOnlyDisplayFields() {
		ProviderPaymentCommand command = command();
		var creation = client.create(command, instruction(), REQUESTED_AT);

		assertEquals(ProviderResultStatus.PENDING, creation.result().status());
		assertEquals("ORD-PIX", creation.result().externalOrderId());
		assertEquals("PAY-PIX", creation.result().externalPaymentId());
		assertEquals(REQUESTED_AT.plusSeconds(86400), creation.result().providerExpiresAt());
		assertEquals("000201BRPIX", creation.instructions().copyAndPaste());
		assertEquals("aVZCT1I=", creation.instructions().qrCodeBase64());
		assertEquals(ticketUrl, creation.instructions().ticketUrl());
		assertEquals(REQUESTED_AT.plusSeconds(86400), creation.instructions().expiresAt());
		assertEquals(command.idempotencyKey().toString(), receivedKey.get());
		JsonNode body = mapper.readTree(receivedBody.get());
		assertEquals("automatic", body.path("processing_mode").asText());
		assertEquals("50.00", body.path("total_amount").asText());
		assertEquals(command.idempotencyKey().toString(), body.path("external_reference").asText());
		assertEquals("buyer@testuser.com", body.path("payer").path("email").asText());
		JsonNode payment = body.path("transactions").path("payments").get(0);
		assertEquals("50.00", payment.path("amount").asText());
		assertEquals("PT24H", payment.path("expiration_time").asText());
		assertEquals("pix", payment.path("payment_method").path("id").asText());
		assertEquals("bank_transfer", payment.path("payment_method").path("type").asText());
	}

	@Test
	void acceptsAsynchronousOrderWithoutQrForLaterRefresh() {
		includePayment = false;
		var creation = client.create(command(), instruction(), REQUESTED_AT);
		assertEquals("ORD-PIX", creation.result().externalOrderId());
		assertNull(creation.result().externalPaymentId());
		assertNull(creation.instructions());
	}

	@Test
	void doesNotExposeQrFromAnAlreadyProcessedOrder() {
		orderStatus = "processed";
		var creation = client.create(command(), instruction(), REQUESTED_AT);
		assertEquals(ProviderResultStatus.PENDING, creation.result().status());
		assertNull(creation.instructions());
	}

	@Test
	void rejectsMismatchedAmountWithoutReturningInstructions() {
		wrongAmount = true;
		assertThrows(PaymentProviderTemporaryException.class,
				() -> client.create(command(), instruction(), REQUESTED_AT));
	}

	@Test
	void rejectsUntrustedTicketUrlWithoutReturningInstructions() {
		ticketUrl = "https://attacker.example/pay";
		assertThrows(PaymentProviderTemporaryException.class,
				() -> client.create(command(), instruction(), REQUESTED_AT));
	}

	@Test
	void ambiguousHttpFailureIsRetryable() {
		responseCode = 402;
		assertThrows(PaymentProviderTemporaryException.class,
				() -> client.create(command(), instruction(), REQUESTED_AT));
	}

	@Test
	void rejectsUnexpectedPayerFieldsBeforeCallingProvider() {
		byte[] invalid = "{\"payerEmail\":\"buyer@testuser.com\",\"pan\":\"4111111111111111\"}"
				.getBytes(StandardCharsets.UTF_8);
		assertThrows(PaymentValidationException.class,
				() -> client.create(command(), invalid, REQUESTED_AT));
		assertEquals(0, calls.get());
	}

	private static ProviderPaymentCommand command() {
		return new ProviderPaymentCommand(UUID.randomUUID(), UUID.randomUUID(), PaymentReferenceType.ORDER,
				UUID.randomUUID(), new BigDecimal("50.00"), "BRL", UUID.randomUUID(), PaymentMethod.PIX);
	}

	private static byte[] instruction() {
		return "{\"payerEmail\":\"buyer@testuser.com\"}".getBytes(StandardCharsets.UTF_8);
	}
}
