package com.spacefit.order.api;

import com.spacefit.order.CheckoutOrderView;
import com.spacefit.order.FulfillmentType;
import com.spacefit.order.application.OrderPaymentService;
import com.spacefit.payment.*;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentCustomer;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OrderPaymentControllerTest {
	private final OrderPaymentService service = mock(OrderPaymentService.class);
	private final CurrentCustomer customer = mock(CurrentCustomer.class);
	private final CorrelationContext correlation = mock(CorrelationContext.class);
	private final ObjectMapper mapper = new ObjectMapper();
	private final OrderPaymentController controller =
			new OrderPaymentController(service, customer, correlation, mapper);
	private final UUID orderId = UUID.randomUUID();
	private final UUID customerId = UUID.randomUUID();
	private final UUID paymentId = UUID.randomUUID();

	@Test
	void acceptedResponseContainsOnlyIdentifiersAndStatus() {
		when(customer.findCustomerId()).thenReturn(Optional.of(customerId));
		when(correlation.correlationId()).thenReturn(UUID.randomUUID());
		UUID requestId = UUID.randomUUID();
		UUID attemptId = UUID.randomUUID();
		when(service.queue(eq(orderId), eq(customerId), eq(requestId),
				eq(PaymentAttemptMethod.CREDIT_CARD), any(byte[].class), any(UUID.class)))
				.thenReturn(new PaymentAttemptAcceptedView(paymentId, attemptId,
						PaymentAttemptMethod.CREDIT_CARD, PaymentAttemptState.QUEUED,
						"/api/v1/orders/" + orderId));
		var response = controller.createAttempt(orderId, mapper.readTree("""
				{"clientRequestId":"%s","method":"CREDIT_CARD","cardToken":"tok_private",
				 "paymentMethodId":"master","installments":1,
				 "payer":{"email":"buyer@example.com"}}
				""".formatted(requestId)));
		assertEquals(202, response.getStatusCode().value());
		assertEquals("no-store", response.getHeaders().getCacheControl());
		assertEquals(attemptId, response.getBody().attemptId());
		assertFalse(mapper.writeValueAsString(response.getBody()).contains("tok_private"));
	}

	@Test
	void pollingReturnsCurrentAttemptAndPixOnly() {
		when(customer.findCustomerId()).thenReturn(Optional.of(customerId));
		UUID attemptId = UUID.randomUUID();
		Instant now = Instant.now();
		var order = new CheckoutOrderView(orderId, "SF-00000001", customerId,
				paymentId, UUID.randomUUID(), new BigDecimal("10.00"), BigDecimal.ZERO,
				new BigDecimal("10.00"), FulfillmentType.PICKUP, "PENDING_PAYMENT");
		var payment = new PaymentView(paymentId, PaymentReferenceType.ORDER, orderId,
				PaymentProviderType.MERCADO_PAGO, PaymentStatus.PENDING, order.total(), "BRL",
				null, now, now, 0);
		when(service.get(orderId, customerId)).thenReturn(new OrderPaymentService.OrderPaymentSnapshot(
				order, payment, new PaymentAttemptView(attemptId, PaymentAttemptMethod.PIX,
						PaymentAttemptState.PENDING_PROVIDER, null, now.plusSeconds(3600), now),
				new PixInstructionsView(paymentId, attemptId, "000201", null, null,
						now.plusSeconds(3600))));
		var response = controller.get(orderId);
		assertEquals(200, response.getStatusCode().value());
		assertEquals("no-store", response.getHeaders().getCacheControl());
		assertEquals("000201", response.getBody().attempt().pix().copyAndPaste());
		assertFalse(mapper.writeValueAsString(response.getBody()).contains("externalOrderId"));
	}

	@Test
	void exposesHistoricalDeliveryFactsAndAcceptanceWithoutPrivateAuditFields() {
		when(customer.findCustomerId()).thenReturn(Optional.of(customerId));
		Instant prepared = Instant.parse("2026-09-30T10:00:00Z");
		Instant shipped = prepared.plusSeconds(60), delivered = shipped.plusSeconds(60);
		var acceptance = new com.spacefit.order.DeliveryAcceptanceView("external-store-delivery", "historical-v1",
				"Original notice", true, prepared.minusSeconds(60));
		var order = new CheckoutOrderView(orderId, "SF-1", customerId, paymentId, UUID.randomUUID(),
				BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.TEN, FulfillmentType.DELIVERY, "DELIVERED",
				prepared, shipped, delivered, acceptance);
		var payment = new PaymentView(paymentId, PaymentReferenceType.ORDER, orderId, PaymentProviderType.FAKE,
				PaymentStatus.APPROVED, BigDecimal.TEN, "BRL", null, prepared, delivered, 0);
		when(service.get(orderId, customerId)).thenReturn(new OrderPaymentService.OrderPaymentSnapshot(order, payment, null, null));
		var body = controller.get(orderId).getBody();
		assertEquals("DELIVERED", body.orderStatus());
		assertEquals(delivered, body.deliveredAt());
		assertEquals(acceptance, body.deliveryAcceptance());
		String json = mapper.writeValueAsString(body);
		assertFalse(json.contains("actorId"));
		assertFalse(json.contains("correlationId"));
		assertTrue(json.contains("historical-v1"));
	}
}
