package com.spacefit.payment.api.webhook;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.spacefit.payment.application.port.OrderWebhookReceiver;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payments/webhooks/mercado-pago")
public class MercadoPagoOrderWebhookController {
	private final MercadoPagoOrderSignatureVerifier verifier;
	private final OrderWebhookReceiver inbox;
	private final ObjectMapper mapper;

	public MercadoPagoOrderWebhookController(MercadoPagoOrderSignatureVerifier verifier,
			OrderWebhookReceiver inbox, ObjectMapper mapper) {
		this.verifier = verifier;
		this.inbox = inbox;
		this.mapper = mapper;
	}

	@PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Void> receive(@RequestParam MultiValueMap<String, String> parameters,
			@RequestHeader HttpHeaders headers, @RequestBody byte[] body) {
		if (!verifier.configured()) return ResponseEntity.status(503).build();
		String orderId = one(parameters.get("data.id"));
		String type = one(parameters.get("type"));
		String requestId = one(headers.get("x-request-id"));
		String signature = one(headers.get("x-signature"));
		String timestamp = verifier.verifiedTimestamp(orderId, requestId, signature);
		if (timestamp == null) return ResponseEntity.status(401).build();
		if (!"order".equals(type) || body.length == 0 || body.length > 65536) {
			return ResponseEntity.badRequest().build();
		}
		try {
			JsonNode notification = mapper.readTree(body);
			if (notification == null || !"order".equals(notification.path("type").asText())
					|| !orderId.equals(notification.path("data").path("id").asText())) {
				return ResponseEntity.badRequest().build();
			}
		} catch (RuntimeException exception) {
			return ResponseEntity.badRequest().build();
		}
		inbox.receive(requestId, orderId, timestamp);
		return ResponseEntity.ok().build();
	}

	private static String one(List<String> values) {
		return values != null && values.size() == 1 ? values.getFirst() : null;
	}
}
