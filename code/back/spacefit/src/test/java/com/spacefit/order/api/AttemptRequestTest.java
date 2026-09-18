package com.spacefit.order.api;

import com.spacefit.payment.PaymentAttemptMethod;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AttemptRequestTest {
	private final ObjectMapper mapper = new ObjectMapper();
	private final String id = UUID.randomUUID().toString();

	@Test
	void cardInstructionContainsOnlyProviderFields() {
		AttemptRequest request = parse("""
				{"clientRequestId":"%s","method":"CREDIT_CARD","cardToken":"tok_test",
				 "paymentMethodId":"master","installments":2,"payer":{"email":"buyer@example.com"}}
				""".formatted(id));
		assertEquals(PaymentAttemptMethod.CREDIT_CARD, request.method());
		String instruction = new String(request.instruction(), StandardCharsets.UTF_8);
		assertTrue(instruction.contains("tok_test"));
		assertFalse(instruction.contains("clientRequestId"));
	}

	@Test
	void pixAndFakeHaveDistinctInputs() {
		assertEquals(PaymentAttemptMethod.PIX, parse("""
				{"clientRequestId":"%s","method":"PIX","payer":{"email":"buyer@example.com"}}
				""".formatted(id)).method());
		assertNull(parse("""
				{"clientRequestId":"%s","method":"FAKE"}
				""".formatted(id)).instruction());
	}

	@Test
	void rejectsAmountsOutcomesAndUnneededPayerIdentifiers() {
		for (String extra : new String[] {"\"amount\":1", "\"status\":\"APPROVED\"",
				"\"issuerId\":\"123\""}) {
			assertThrows(InvalidAttemptRequestException.class, () -> parse("""
					{"clientRequestId":"%s","method":"FAKE",%s}
					""".formatted(id, extra)));
		}
		assertThrows(InvalidAttemptRequestException.class, () -> parse("""
				{"clientRequestId":"%s","method":"PIX",
				 "payer":{"email":"buyer@example.com","identificationNumber":"123"}}
				""".formatted(id)));
	}

	private AttemptRequest parse(String json) {
		return AttemptRequest.parse(mapper.readTree(json), mapper);
	}
}
