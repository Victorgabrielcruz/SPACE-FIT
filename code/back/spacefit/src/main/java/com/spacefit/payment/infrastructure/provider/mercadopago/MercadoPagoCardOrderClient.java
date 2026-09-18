package com.spacefit.payment.infrastructure.provider.mercadopago;

import com.spacefit.payment.application.PaymentProviderTemporaryException;
import com.spacefit.payment.application.port.ProviderPaymentCommand;
import com.spacefit.payment.application.port.ProviderResult;
import com.spacefit.payment.application.port.ProviderResultStatus;
import com.spacefit.payment.domain.PaymentValidationException;
import com.spacefit.payment.domain.payment.PaymentMethod;
import com.spacefit.payment.infrastructure.config.MercadoPagoProperties;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Creates a card order; a later GET reconciliation owns the definitive payment transition. */
public final class MercadoPagoCardOrderClient {
	private static final URI ORDERS_URI = URI.create("https://api.mercadopago.com/v1/orders");
	private final HttpClient http;
	private final ObjectMapper mapper;
	private final MercadoPagoProperties settings;
	private final URI ordersUri;

	public MercadoPagoCardOrderClient(HttpClient http, ObjectMapper mapper, MercadoPagoProperties settings) {
		this(http, mapper, settings, ORDERS_URI);
	}

	MercadoPagoCardOrderClient(HttpClient http, ObjectMapper mapper, MercadoPagoProperties settings, URI ordersUri) {
		this.http = http;
		this.mapper = mapper;
		this.settings = settings;
		this.ordersUri = ordersUri;
	}

	public ProviderResult create(ProviderPaymentCommand command, byte[] instruction) {
		if (command == null || command.method() != PaymentMethod.CREDIT_CARD
				&& command.method() != PaymentMethod.DEBIT_CARD) {
			throw new PaymentValidationException("Mercado Pago card order requires a card method");
		}
		if (settings.getAccessToken() == null || settings.getAccessToken().isBlank()) {
			throw new IllegalStateException("Mercado Pago access-token is not configured");
		}
		CardInstruction card = parseInstruction(instruction);
		String amount = command.amount().setScale(2).toPlainString();
		String reference = command.idempotencyKey().toString();
		Map<String, Object> paymentMethod = Map.of("id", card.paymentMethodId(),
				"type", command.method() == PaymentMethod.CREDIT_CARD ? "credit_card" : "debit_card",
				"token", card.token(), "installments", card.installments());
		Map<String, Object> body = Map.of("type", "online", "processing_mode", "automatic",
				"external_reference", reference, "total_amount", amount,
				"payer", Map.of("email", card.payerEmail()),
				"transactions", Map.of("payments", List.of(Map.of("amount", amount,
						"payment_method", paymentMethod))));
		HttpRequest request = HttpRequest.newBuilder(ordersUri)
				.timeout(Duration.ofSeconds(15))
				.header("Authorization", "Bearer " + settings.getAccessToken())
				.header("Content-Type", "application/json")
				.header("X-Idempotency-Key", reference)
				.POST(HttpRequest.BodyPublishers.ofByteArray(mapper.writeValueAsBytes(body)))
				.build();
		try {
			HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
			// A 402 may already have created an order. Never infer a commercial refusal from HTTP alone.
			if (response.statusCode() != 201 && response.statusCode() != 200) {
				throw new PaymentProviderTemporaryException();
			}
			return accepted(response.body(), reference, command.amount());
		} catch (IOException exception) {
			throw new PaymentProviderTemporaryException();
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new PaymentProviderTemporaryException();
		}
	}

	private CardInstruction parseInstruction(byte[] instruction) {
		if (instruction == null || instruction.length == 0 || instruction.length > 4096) {
			throw new PaymentValidationException("Card instruction is missing or too large");
		}
		try {
			JsonNode node = mapper.readTree(instruction);
			if (!node.isObject() || node.size() != 4) {
				throw new PaymentValidationException("Card instruction is invalid");
			}
			String token = requiredText(node, "token", 256);
			String paymentMethodId = requiredText(node, "paymentMethodId", 40);
			String payerEmail = requiredText(node, "payerEmail", 254);
			JsonNode installments = node.path("installments");
			int count = installments.asInt(-1);
			if (count < 1 || count > 24 || !installments.isIntegralNumber()
					|| !payerEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
				throw new PaymentValidationException("Card instruction is invalid");
			}
			return new CardInstruction(token, paymentMethodId, payerEmail, count);
		} catch (PaymentValidationException exception) {
			throw exception;
		} catch (RuntimeException exception) {
			throw new PaymentValidationException("Card instruction is invalid");
		}
	}

	private static String requiredText(JsonNode node, String key, int maxLength) {
		JsonNode value = node.path(key);
		if (!value.isTextual()) throw new PaymentValidationException("Card instruction is invalid");
		String text = value.asText();
		if (text.isBlank() || text.length() > maxLength || !text.equals(text.trim())
				|| text.chars().anyMatch(Character::isISOControl)) {
			throw new PaymentValidationException("Card instruction is invalid");
		}
		return text;
	}

	private ProviderResult accepted(byte[] response, String reference, BigDecimal amount) {
		try {
			JsonNode order = mapper.readTree(response);
			String id = requiredText(order, "id", 128);
			if (!reference.equals(requiredText(order, "external_reference", 64))
					|| new BigDecimal(requiredText(order, "total_amount", 40)).compareTo(amount) != 0
					|| order.path("country_code").isTextual()
						&& !"BRA".equals(order.path("country_code").asText())
					|| order.path("currency_id").isTextual()
						&& !"BRL".equals(order.path("currency_id").asText())) {
				throw new PaymentProviderTemporaryException();
			}
			JsonNode payments = order.path("transactions").path("payments");
			if (!payments.isArray() || payments.size() != 1) throw new PaymentProviderTemporaryException();
			JsonNode payment = payments.get(0);
			if (new BigDecimal(requiredText(payment, "amount", 40)).compareTo(amount) != 0) {
				throw new PaymentProviderTemporaryException();
			}
			String paymentId = payment.path("id").isTextual()
					? requiredText(payment, "id", 128) : null;
			return new ProviderResult(ProviderResultStatus.PENDING, id, paymentId, null, null);
		} catch (PaymentProviderTemporaryException exception) {
			throw exception;
		} catch (RuntimeException exception) {
			// A malformed successful response may still represent a charge. Reconcile before retrying.
			throw new PaymentProviderTemporaryException();
		}
	}

	private record CardInstruction(String token, String paymentMethodId, String payerEmail, int installments) { }
}
