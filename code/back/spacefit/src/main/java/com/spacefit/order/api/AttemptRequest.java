package com.spacefit.order.api;

import com.spacefit.payment.PaymentAttemptMethod;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Strict input allowlist; amount, status and provider outcome cannot be submitted. */
record AttemptRequest(UUID clientRequestId, PaymentAttemptMethod method, byte[] instruction) {
	static AttemptRequest parse(JsonNode body, ObjectMapper mapper) {
		if (body == null || !body.isObject()) invalid();
		String methodName = text(body, "method", 24);
		PaymentAttemptMethod method;
		try { method = PaymentAttemptMethod.valueOf(methodName); }
		catch (IllegalArgumentException exception) { throw new InvalidAttemptRequestException(); }
		UUID requestId;
		try { requestId = UUID.fromString(text(body, "clientRequestId", 36)); }
		catch (IllegalArgumentException exception) { throw new InvalidAttemptRequestException(); }
		if (method == PaymentAttemptMethod.FAKE) {
			keys(body, Set.of("clientRequestId", "method"));
			return new AttemptRequest(requestId, method, null);
		}
		if (method == PaymentAttemptMethod.PIX) {
			keys(body, Set.of("clientRequestId", "method", "payer"));
			String email = payerEmail(body);
			return new AttemptRequest(requestId, method,
					mapper.writeValueAsBytes(Map.of("payerEmail", email)));
		}
		keys(body, Set.of("clientRequestId", "method", "cardToken", "paymentMethodId",
				"installments", "payer"));
		String token = text(body, "cardToken", 256);
		String paymentMethodId = text(body, "paymentMethodId", 40);
		JsonNode installments = body.path("installments");
		if (!installments.isIntegralNumber() || installments.asInt(-1) < 1
				|| installments.asInt(-1) > 24) invalid();
		return new AttemptRequest(requestId, method,
				mapper.writeValueAsBytes(Map.of("token", token, "paymentMethodId", paymentMethodId,
						"installments", installments.asInt(), "payerEmail", payerEmail(body))));
	}

	private static String payerEmail(JsonNode body) {
		JsonNode payer = body.path("payer");
		keys(payer, Set.of("email"));
		String email = text(payer, "email", 254);
		if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) invalid();
		return email;
	}

	private static String text(JsonNode node, String key, int max) {
		JsonNode value = node.path(key);
		if (!value.isTextual()) throw new InvalidAttemptRequestException();
		String text = value.asText();
		if (text.isBlank() || text.length() > max || !text.equals(text.trim())
				|| text.chars().anyMatch(Character::isISOControl)) invalid();
		return text;
	}

	private static void keys(JsonNode node, Set<String> allowed) {
		if (!node.isObject()) invalid();
		node.properties().forEach(entry -> {
			if (!allowed.contains(entry.getKey())) invalid();
		});
	}

	private static void invalid() { throw new InvalidAttemptRequestException(); }
}
