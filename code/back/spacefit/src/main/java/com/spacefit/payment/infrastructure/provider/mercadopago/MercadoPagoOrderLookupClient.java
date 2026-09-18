package com.spacefit.payment.infrastructure.provider.mercadopago;

import com.spacefit.payment.application.PaymentProviderTemporaryException;
import com.spacefit.payment.application.port.ProviderOrderSnapshot;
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
import java.time.format.DateTimeFormatter;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

/** Fetches an authenticated order and discards all provider fields except reconciliation data. */
public final class MercadoPagoOrderLookupClient {
	private static final URI ORDERS_URI = URI.create("https://api.mercadopago.com/v1/orders/");
	private final HttpClient http;
	private final ObjectMapper mapper;
	private final MercadoPagoProperties settings;
	private final URI ordersUri;

	public MercadoPagoOrderLookupClient(HttpClient http, ObjectMapper mapper, MercadoPagoProperties settings) {
		this(http, mapper, settings, ORDERS_URI);
	}

	MercadoPagoOrderLookupClient(HttpClient http, ObjectMapper mapper,
			MercadoPagoProperties settings, URI ordersUri) {
		this.http = http;
		this.mapper = mapper;
		this.settings = settings;
		this.ordersUri = ordersUri;
	}

	public ProviderOrderSnapshot get(String orderId) {
		if (orderId == null || !orderId.matches("[A-Za-z0-9_-]{1,128}")
				|| settings.getAccessToken() == null || settings.getAccessToken().isBlank()) {
			throw new PaymentProviderTemporaryException();
		}
		HttpRequest request = HttpRequest.newBuilder(ordersUri.resolve(orderId))
				.timeout(Duration.ofSeconds(15))
				.header("Authorization", "Bearer " + settings.getAccessToken())
				.header("Accept", "application/json")
				.GET().build();
		try {
			HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
			if (response.statusCode() != 200 || response.body().length > 262144) {
				throw new PaymentProviderTemporaryException();
			}
			return parse(response.body(), orderId);
		} catch (IOException exception) {
			throw new PaymentProviderTemporaryException();
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new PaymentProviderTemporaryException();
		}
	}

	/** Finds an order after an ambiguous create response; an empty result never proves no charge. */
	public Optional<ProviderOrderSnapshot> findByAttempt(UUID attemptId, Instant createdAt) {
		if (attemptId == null || createdAt == null || settings.getAccessToken() == null
				|| settings.getAccessToken().isBlank()) throw new PaymentProviderTemporaryException();
		String begin = encode(DateTimeFormatter.ISO_INSTANT.format(createdAt.minusSeconds(300)));
		String end = encode(DateTimeFormatter.ISO_INSTANT.format(createdAt.plusSeconds(172800)));
		URI searchUri = URI.create(ordersUri.toString().replaceFirst("/$", "")
				+ "?begin_date=" + begin + "&end_date=" + end
				+ "&external_reference=" + attemptId + "&type=online");
		HttpRequest request = HttpRequest.newBuilder(searchUri).timeout(Duration.ofSeconds(15))
				.header("Authorization", "Bearer " + settings.getAccessToken())
				.header("Accept", "application/json").GET().build();
		try {
			HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
			if (response.statusCode() != 200 || response.body().length > 262144) {
				throw new PaymentProviderTemporaryException();
			}
			JsonNode root = mapper.readTree(response.body());
			JsonNode data = root.path("data");
			if (!data.isArray() || data.size() > 1) throw new PaymentProviderTemporaryException();
			JsonNode total = root.path("paging").path("total");
			if (!total.isMissingNode() && (!total.isIntegralNumber() || total.asInt() != data.size())) {
				throw new PaymentProviderTemporaryException();
			}
			if (data.isEmpty()) return Optional.empty();
			JsonNode candidate = data.get(0);
			if (!attemptId.toString().equals(text(candidate, "external_reference", 64))) {
				throw new PaymentProviderTemporaryException();
			}
			return Optional.of(get(text(candidate, "id", 128)));
		} catch (IOException exception) {
			throw new PaymentProviderTemporaryException();
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new PaymentProviderTemporaryException();
		} catch (PaymentProviderTemporaryException exception) {
			throw exception;
		} catch (RuntimeException exception) {
			throw new PaymentProviderTemporaryException();
		}
	}

	private static String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}

	private ProviderOrderSnapshot parse(byte[] body, String requestedId) {
		try {
			JsonNode order = mapper.readTree(body);
			if (!requestedId.equals(text(order, "id", 128))
					|| !"online".equals(text(order, "type", 32))) {
				throw new PaymentProviderTemporaryException();
			}
			UUID attemptId = UUID.fromString(text(order, "external_reference", 64));
			BigDecimal amount = amount(order, "total_amount");
			String country = text(order, "country_code", 3);
			if (!"BR".equals(country) && !"BRA".equals(country)) {
				throw new PaymentProviderTemporaryException();
			}
			String currency = optionalText(order, "currency_id", 3);
			if (currency != null && !"BRL".equals(currency)) {
				throw new PaymentProviderTemporaryException();
			}
			String orderStatus = text(order, "status", 32);
			String detail = optionalText(order, "status_detail", 64);
			ProviderOrderSnapshot.Status status = status(orderStatus, detail);
			JsonNode payments = order.path("transactions").path("payments");
			String paymentId = null;
			String methodType = null;
			if (!payments.isMissingNode() && !payments.isNull()) {
				if (!payments.isArray() || payments.size() > 1) throw new PaymentProviderTemporaryException();
				if (payments.size() == 1) {
					JsonNode payment = payments.get(0);
					if (amount(payment, "amount").compareTo(amount) != 0) {
						throw new PaymentProviderTemporaryException();
					}
					paymentId = optionalText(payment, "id", 128);
					methodType = optionalText(payment.path("payment_method"), "type", 32);
					if (status == ProviderOrderSnapshot.Status.APPROVED
							&& (!"processed".equals(text(payment, "status", 32))
								|| !"accredited".equals(text(payment, "status_detail", 64)))) {
						throw new PaymentProviderTemporaryException();
					}
				}
			}
			if (status == ProviderOrderSnapshot.Status.APPROVED) {
				if (paymentId == null || methodType == null || payments.size() != 1
						|| amount(order, "total_paid_amount").compareTo(amount) != 0) {
					throw new PaymentProviderTemporaryException();
				}
			}
			return new ProviderOrderSnapshot(requestedId, attemptId, amount, "BRL",
					status, paymentId, methodType);
		} catch (PaymentProviderTemporaryException exception) {
			throw exception;
		} catch (RuntimeException exception) {
			throw new PaymentProviderTemporaryException();
		}
	}

	private static ProviderOrderSnapshot.Status status(String status, String detail) {
		return switch (status) {
			case "processed" -> "accredited".equals(detail)
					? ProviderOrderSnapshot.Status.APPROVED : ProviderOrderSnapshot.Status.UNSUPPORTED;
			case "created", "processing", "action_required" -> ProviderOrderSnapshot.Status.PENDING;
			case "failed" -> ProviderOrderSnapshot.Status.REJECTED;
			case "expired" -> ProviderOrderSnapshot.Status.EXPIRED;
			case "canceled" -> ProviderOrderSnapshot.Status.CANCELLED;
			default -> ProviderOrderSnapshot.Status.UNSUPPORTED;
		};
	}

	private static BigDecimal amount(JsonNode node, String field) {
		BigDecimal value = new BigDecimal(text(node, field, 40));
		if (value.signum() <= 0 || value.scale() > 2) throw new PaymentProviderTemporaryException();
		return value;
	}

	private static String optionalText(JsonNode node, String field, int maxLength) {
		return node.path(field).isTextual() ? text(node, field, maxLength) : null;
	}

	private static String text(JsonNode node, String field, int maxLength) {
		JsonNode value = node.path(field);
		if (!value.isTextual() || value.asText().isBlank() || value.asText().length() > maxLength
				|| !value.asText().equals(value.asText().trim())) {
			throw new PaymentProviderTemporaryException();
		}
		return value.asText();
	}
}
