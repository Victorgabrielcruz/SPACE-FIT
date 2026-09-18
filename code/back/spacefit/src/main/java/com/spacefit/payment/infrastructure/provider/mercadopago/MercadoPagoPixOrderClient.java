package com.spacefit.payment.infrastructure.provider.mercadopago;

import com.spacefit.payment.PixInstructionsView;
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
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Creates one Pix order; a later authenticated GET confirms its definitive status. */
public final class MercadoPagoPixOrderClient {
	private static final URI ORDERS_URI = URI.create("https://api.mercadopago.com/v1/orders");
	private static final Duration PIX_EXPIRATION = Duration.ofHours(24);
	private final HttpClient http;
	private final ObjectMapper mapper;
	private final MercadoPagoProperties settings;
	private final URI ordersUri;

	public MercadoPagoPixOrderClient(HttpClient http, ObjectMapper mapper, MercadoPagoProperties settings) {
		this(http, mapper, settings, ORDERS_URI);
	}

	MercadoPagoPixOrderClient(HttpClient http, ObjectMapper mapper,
			MercadoPagoProperties settings, URI ordersUri) {
		this.http = http;
		this.mapper = mapper;
		this.settings = settings;
		this.ordersUri = ordersUri;
	}

	public PixOrderCreation create(ProviderPaymentCommand command, byte[] instruction,
			Instant attemptCreatedAt) {
		if (command == null || command.method() != PaymentMethod.PIX || attemptCreatedAt == null) {
			throw new PaymentValidationException("Mercado Pago Pix order requires a Pix attempt");
		}
		if (settings.getAccessToken() == null || settings.getAccessToken().isBlank()) {
			throw new IllegalStateException("Mercado Pago access-token is not configured");
		}
		String payerEmail = parseEmail(instruction);
		String amount = command.amount().setScale(2).toPlainString();
		String reference = command.idempotencyKey().toString();
		Map<String, Object> payment = Map.of("amount", amount, "expiration_time", "PT24H",
				"payment_method", Map.of("id", "pix", "type", "bank_transfer"));
		Map<String, Object> body = Map.of("type", "online", "processing_mode", "automatic",
				"external_reference", reference, "total_amount", amount,
				"payer", Map.of("email", payerEmail),
				"transactions", Map.of("payments", List.of(payment)));
		HttpRequest request = HttpRequest.newBuilder(ordersUri)
				.timeout(Duration.ofSeconds(15))
				.header("Authorization", "Bearer " + settings.getAccessToken())
				.header("Content-Type", "application/json")
				.header("X-Idempotency-Key", reference)
				.POST(HttpRequest.BodyPublishers.ofByteArray(mapper.writeValueAsBytes(body)))
				.build();
		try {
			HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
			if (response.statusCode() != 201 && response.statusCode() != 200) {
				throw new PaymentProviderTemporaryException();
			}
			return accepted(response.body(), command, attemptCreatedAt.plus(PIX_EXPIRATION));
		} catch (IOException exception) {
			throw new PaymentProviderTemporaryException();
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new PaymentProviderTemporaryException();
		}
	}

	private String parseEmail(byte[] instruction) {
		if (instruction == null || instruction.length == 0 || instruction.length > 4096) {
			throw new PaymentValidationException("Pix instruction is missing or too large");
		}
		try {
			JsonNode node = mapper.readTree(instruction);
			JsonNode email = node.path("payerEmail");
			if (!node.isObject() || node.size() != 1 || !email.isTextual()) {
				throw new PaymentValidationException("Pix instruction is invalid");
			}
			String value = email.asText();
			if (value.length() > 254 || !value.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
				throw new PaymentValidationException("Pix instruction is invalid");
			}
			return value;
		} catch (PaymentValidationException exception) {
			throw exception;
		} catch (RuntimeException exception) {
			throw new PaymentValidationException("Pix instruction is invalid");
		}
	}

	private PixOrderCreation accepted(byte[] response, ProviderPaymentCommand command, Instant expiresAt) {
		try {
			JsonNode order = mapper.readTree(response);
			String orderId = text(order, "id", 128);
			if (!command.idempotencyKey().toString().equals(text(order, "external_reference", 64))
					|| new BigDecimal(text(order, "total_amount", 40)).compareTo(command.amount()) != 0
					|| order.path("country_code").isTextual()
						&& !"BRA".equals(order.path("country_code").asText())) {
				throw new PaymentProviderTemporaryException();
			}
			JsonNode payments = order.path("transactions").path("payments");
			String paymentId = null;
			PixInstructionsView display = null;
			if (!payments.isMissingNode() && (!payments.isArray() || payments.size() > 1)) {
				throw new PaymentProviderTemporaryException();
			}
			if (payments.isArray() && payments.size() == 1) {
				JsonNode payment = payments.get(0);
				if (new BigDecimal(text(payment, "amount", 40)).compareTo(command.amount()) != 0) {
					throw new PaymentProviderTemporaryException();
				}
				paymentId = optionalText(payment, "id", 128);
				JsonNode method = payment.path("payment_method");
				if (method.isObject()) {
					if (method.path("id").isTextual() && !"pix".equals(method.path("id").asText())
							|| method.path("type").isTextual()
								&& !"bank_transfer".equals(method.path("type").asText())) {
						throw new PaymentProviderTemporaryException();
					}
					String qr = optionalText(method, "qr_code", 4096);
					String image = optionalText(method, "qr_code_base64", 131072);
					String ticket = optionalText(method, "ticket_url", 2048);
					if ("action_required".equals(order.path("status").asText())
							&& (qr != null || image != null || ticket != null)) {
						display = new PixInstructionsView(command.paymentId(), command.idempotencyKey(),
								qr, image, ticket, expiresAt);
					}
				}
			}
			return new PixOrderCreation(new ProviderResult(ProviderResultStatus.PENDING,
					orderId, paymentId, null, expiresAt), display);
		} catch (PaymentProviderTemporaryException exception) {
			throw exception;
		} catch (RuntimeException exception) {
			// A created order may have been processed despite a malformed response.
			throw new PaymentProviderTemporaryException();
		}
	}

	private static String optionalText(JsonNode node, String field, int maxLength) {
		JsonNode value = node.path(field);
		return value.isTextual() ? text(node, field, maxLength) : null;
	}

	private static String text(JsonNode node, String field, int maxLength) {
		JsonNode value = node.path(field);
		if (!value.isTextual() || value.asText().isBlank() || value.asText().length() > maxLength
				|| !value.asText().equals(value.asText().trim())) {
			throw new PaymentProviderTemporaryException();
		}
		return value.asText();
	}

	public record PixOrderCreation(ProviderResult result, PixInstructionsView instructions) { }
}
