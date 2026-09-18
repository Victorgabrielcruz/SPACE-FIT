package com.spacefit.payment.api.webhook;

import tools.jackson.databind.ObjectMapper;
import com.spacefit.payment.application.port.OrderWebhookReceiver;
import com.spacefit.payment.infrastructure.config.MercadoPagoProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MercadoPagoOrderWebhookControllerTest {
	private static final String SECRET = "test-webhook-secret";
	private static final String ORDER_ID = "ORDTST01ABCdef";
	private static final String REQUEST_ID = "request-123";
	private static final String TIMESTAMP = "1742505638683";
	private final List<String> received = new ArrayList<>();
	private final MercadoPagoProperties properties = new MercadoPagoProperties();
	private final MockMvc mvc;

	MercadoPagoOrderWebhookControllerTest() {
		properties.setWebhookSecret(SECRET);
		OrderWebhookReceiver inbox = (requestId, orderId, timestamp) ->
				received.add(requestId + "/" + orderId + "/" + timestamp);
		mvc = MockMvcBuilders.standaloneSetup(new MercadoPagoOrderWebhookController(
				new MercadoPagoOrderSignatureVerifier(properties), inbox, new ObjectMapper())).build();
	}

	@Test
	void acceptsSignedOrderAndStoresOnlyItsPointer() throws Exception {
		mvc.perform(post("/api/v1/payments/webhooks/mercado-pago")
				.param("type", "order").param("data.id", ORDER_ID)
				.header("x-request-id", REQUEST_ID).header("x-signature", signature(ORDER_ID, REQUEST_ID))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"type\":\"order\",\"data\":{\"id\":\"" + ORDER_ID
						+ "\"},\"status\":\"approved\"}"))
				.andExpect(status().isOk());
		assertEquals(List.of(REQUEST_ID + "/" + ORDER_ID + "/" + TIMESTAMP), received);
	}

	@Test
	void rejectsTamperedOrMissingSignatureAndBodyMismatch() throws Exception {
		var base = post("/api/v1/payments/webhooks/mercado-pago")
				.param("type", "order").param("data.id", ORDER_ID)
				.header("x-request-id", REQUEST_ID)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"type\":\"order\",\"data\":{\"id\":\"" + ORDER_ID + "\"}}");
		mvc.perform(base).andExpect(status().isUnauthorized());
		mvc.perform(post("/api/v1/payments/webhooks/mercado-pago")
				.param("type", "order").param("data.id", ORDER_ID.toLowerCase())
				.header("x-request-id", REQUEST_ID).header("x-signature", signature(ORDER_ID, REQUEST_ID))
				.contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"order\",\"data\":{\"id\":\""
						+ ORDER_ID.toLowerCase() + "\"}}"))
				.andExpect(status().isUnauthorized());
		mvc.perform(post("/api/v1/payments/webhooks/mercado-pago")
				.param("type", "order").param("data.id", ORDER_ID)
				.header("x-request-id", REQUEST_ID).header("x-signature", signature(ORDER_ID, REQUEST_ID))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"type\":\"order\",\"data\":{\"id\":\"other\"}}"))
				.andExpect(status().isBadRequest());
		assertEquals(List.of(), received);
	}

	@Test
	void rejectsDuplicateSignatureFieldsAndFailsClosedWithoutSecret() throws Exception {
		mvc.perform(post("/api/v1/payments/webhooks/mercado-pago")
				.param("type", "order").param("data.id", ORDER_ID)
				.header("x-request-id", REQUEST_ID)
				.header("x-signature", signature(ORDER_ID, REQUEST_ID) + ",ts=" + TIMESTAMP)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"type\":\"order\",\"data\":{\"id\":\"" + ORDER_ID + "\"}}"))
				.andExpect(status().isUnauthorized());
		properties.setWebhookSecret("");
		mvc.perform(post("/api/v1/payments/webhooks/mercado-pago")
				.param("type", "order").param("data.id", ORDER_ID)
				.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isServiceUnavailable());
		assertEquals(List.of(), received);
	}

	private static String signature(String orderId, String requestId) throws Exception {
		String manifest = "id:" + orderId + ";request-id:" + requestId + ";ts:" + TIMESTAMP + ";";
		Mac mac = Mac.getInstance("HmacSHA256");
		mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
		return "ts=" + TIMESTAMP + ",v1=" + HexFormat.of().formatHex(
				mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8)));
	}
}
