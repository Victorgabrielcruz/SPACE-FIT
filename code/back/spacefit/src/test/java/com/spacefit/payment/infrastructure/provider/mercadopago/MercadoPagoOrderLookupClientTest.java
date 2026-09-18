package com.spacefit.payment.infrastructure.provider.mercadopago;

import com.spacefit.payment.application.PaymentProviderTemporaryException;
import com.spacefit.payment.application.port.ProviderOrderSnapshot;
import com.spacefit.payment.infrastructure.config.MercadoPagoProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class MercadoPagoOrderLookupClientTest {
	private final UUID attemptId = UUID.randomUUID();
	private final AtomicReference<String> response = new AtomicReference<>();
	private final AtomicReference<String> authorization = new AtomicReference<>();
	private final AtomicReference<String> searchResponse = new AtomicReference<>();
	private final AtomicReference<String> searchQuery = new AtomicReference<>();
	private HttpServer server;
	private MercadoPagoOrderLookupClient client;
	private int statusCode = 200;

	@BeforeEach
	void setUp() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/v1/orders/ORD-123", exchange -> {
			authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
			byte[] body = response.get().getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(statusCode, body.length);
			try (var output = exchange.getResponseBody()) { output.write(body); }
		});
		server.createContext("/v1/orders", exchange -> {
			searchQuery.set(exchange.getRequestURI().getRawQuery());
			authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
			byte[] body = searchResponse.get().getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(statusCode, body.length);
			try (var output = exchange.getResponseBody()) { output.write(body); }
		});
		server.start();
		MercadoPagoProperties settings = new MercadoPagoProperties();
		settings.setAccessToken("APP_USR-test-only");
		client = new MercadoPagoOrderLookupClient(HttpClient.newHttpClient(), new ObjectMapper(), settings,
				URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/v1/orders/"));
		response.set(order("processed", "accredited", "50.00", "BR"));
		searchResponse.set("""
				{"data":[],"paging":{"total":0}}
				""");
	}

	@AfterEach
	void tearDown() {
		server.stop(0);
	}

	@Test
	void fetchesApprovedOrderAndKeepsOnlyAllowlistedFields() {
		ProviderOrderSnapshot snapshot = client.get("ORD-123");
		assertEquals("Bearer APP_USR-test-only", authorization.get());
		assertEquals(ProviderOrderSnapshot.Status.APPROVED, snapshot.status());
		assertEquals(attemptId, snapshot.attemptId());
		assertEquals("PAY-123", snapshot.externalPaymentId());
		assertEquals("credit_card", snapshot.paymentMethodType());
		assertEquals("BRL", snapshot.currency());
	}

	@Test
	void neverApprovesWrongAmountCountryOrTransactionStatus() {
		response.set(order("processed", "accredited", "49.00", "BR"));
		assertThrows(PaymentProviderTemporaryException.class, () -> client.get("ORD-123"));
		response.set(order("processed", "accredited", "50.00", "AR"));
		assertThrows(PaymentProviderTemporaryException.class, () -> client.get("ORD-123"));
		response.set(order("processed", "partially_refunded", "50.00", "BR"));
		assertEquals(ProviderOrderSnapshot.Status.UNSUPPORTED, client.get("ORD-123").status());
	}

	@Test
	void treatsHttpFailuresAndUnknownOrderAsRetryable() {
		statusCode = 429;
		assertThrows(PaymentProviderTemporaryException.class, () -> client.get("ORD-123"));
		statusCode = 200;
		assertThrows(PaymentProviderTemporaryException.class, () -> client.get("ORD-other"));
	}

	@Test
	void searchesByExactAttemptReferenceThenFetchesTrustedOrder() {
		searchResponse.set("""
				{"data":[{"id":"ORD-123","external_reference":"%s"}],"paging":{"total":1}}
				""".formatted(attemptId));
		var result = client.findByAttempt(attemptId, Instant.parse("2026-09-13T10:00:00Z"));
		assertEquals(ProviderOrderSnapshot.Status.APPROVED, result.orElseThrow().status());
		assertEquals("Bearer APP_USR-test-only", authorization.get());
		assertTrue(searchQuery.get().contains("external_reference=" + attemptId));
		assertTrue(searchQuery.get().contains("begin_date="));
	}

	@Test
	void emptySearchIsUnresolvedAndAmbiguousOrMismatchedResultsFailClosed() {
		assertTrue(client.findByAttempt(attemptId, Instant.now()).isEmpty());
		searchResponse.set("""
				{"data":[{"id":"ORD-123","external_reference":"%s"}],"paging":{"total":2}}
				""".formatted(attemptId));
		assertThrows(PaymentProviderTemporaryException.class,
				() -> client.findByAttempt(attemptId, Instant.now()));
		searchResponse.set("""
				{"data":[{"id":"ORD-123","external_reference":"%s"}],"paging":{"total":1}}
				""".formatted(UUID.randomUUID()));
		assertThrows(PaymentProviderTemporaryException.class,
				() -> client.findByAttempt(attemptId, Instant.now()));
	}

	private String order(String status, String detail, String amount, String country) {
		return """
				{"id":"ORD-123","type":"online","external_reference":"%s",
				 "total_amount":"%s","total_paid_amount":"50.00","country_code":"%s",
				 "status":"%s","status_detail":"%s",
				 "transactions":{"payments":[{"id":"PAY-123","amount":"50.00",
				   "status":"processed","status_detail":"accredited",
				   "payment_method":{"type":"credit_card"}}]}}
				""".formatted(attemptId, amount, country, status, detail);
	}
}
