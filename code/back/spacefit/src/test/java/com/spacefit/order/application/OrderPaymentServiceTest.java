package com.spacefit.order.application;

import com.spacefit.order.CheckoutOrderView;
import com.spacefit.order.FulfillmentType;
import com.spacefit.order.application.port.CheckoutOrderStore;
import com.spacefit.payment.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OrderPaymentServiceTest {
	private final CheckoutOrderStore orders = mock(CheckoutOrderStore.class);
	private final PaymentApi payments = mock(PaymentApi.class);
	private final PaymentQueryApi queries = mock(PaymentQueryApi.class);
	private final OrderPaymentService service = new OrderPaymentService(orders, payments, queries);
	private final UUID orderId = UUID.randomUUID();
	private final UUID customerId = UUID.randomUUID();
	private final UUID paymentId = UUID.randomUUID();
	private final CheckoutOrderView order = new CheckoutOrderView(orderId, "SF-00000001", customerId,
			paymentId, UUID.randomUUID(), new BigDecimal("10.00"), BigDecimal.ZERO,
			new BigDecimal("10.00"), FulfillmentType.PICKUP, "PENDING_PAYMENT");

	@Test
	void anotherCustomersOrderNeverReachesPayment() {
		assertThrows(OrderNotFoundException.class, () -> service.queue(orderId, customerId,
				UUID.randomUUID(), PaymentAttemptMethod.FAKE, null, UUID.randomUUID()));
		verify(orders).findOwned(orderId, customerId);
		verifyNoInteractions(payments, queries);
	}

	@Test
	void queuesWithServerPaymentAndOrderReference() {
		ownPayment(PaymentProviderType.FAKE);
		UUID requestId = UUID.randomUUID();
		UUID correlationId = UUID.randomUUID();
		when(payments.queueAttempt(any())).thenReturn(new PaymentAttemptAcceptedView(paymentId,
				UUID.randomUUID(), PaymentAttemptMethod.FAKE, PaymentAttemptState.QUEUED,
				"/api/v1/orders/" + orderId));
		service.queue(orderId, customerId, requestId, PaymentAttemptMethod.FAKE, null, correlationId);
		var captor = org.mockito.ArgumentCaptor.forClass(QueuePaymentAttemptCommand.class);
		verify(payments).queueAttempt(captor.capture());
		assertEquals(paymentId, captor.getValue().paymentId());
		assertEquals(orderId, captor.getValue().referenceId());
		assertEquals(requestId, captor.getValue().clientRequestId());
	}

	@Test
	void mismatchedPaymentIsRejectedBeforeQueue() {
		when(orders.findOwned(orderId, customerId)).thenReturn(Optional.of(order));
		when(queries.findById(paymentId)).thenReturn(Optional.of(new PaymentView(paymentId,
				PaymentReferenceType.ORDER, UUID.randomUUID(), PaymentProviderType.FAKE,
				PaymentStatus.PENDING, order.total(), "BRL", null, Instant.now(), Instant.now(), 0)));
		assertThrows(OrderPaymentConflictException.class, () -> service.queue(orderId,
				customerId, UUID.randomUUID(), PaymentAttemptMethod.FAKE, null, UUID.randomUUID()));
		verifyNoInteractions(payments);
	}

	@Test
	void pollingReturnsOnlyCurrentPixAttemptAndDisplayInstructions() {
		ownPayment(PaymentProviderType.MERCADO_PAGO);
		UUID attemptId = UUID.randomUUID();
		Instant now = Instant.now();
		when(queries.findLatestAttempt(paymentId)).thenReturn(Optional.of(new PaymentAttemptView(
				attemptId, PaymentAttemptMethod.PIX, PaymentAttemptState.PENDING_PROVIDER,
				null, now.plusSeconds(3600), now)));
		when(queries.findPixInstructions(paymentId, attemptId)).thenReturn(Optional.of(
				new PixInstructionsView(paymentId, attemptId, "000201", null, null,
						now.plusSeconds(3600))));
		var result = service.get(orderId, customerId);
		assertEquals(attemptId, result.attempt().attemptId());
		assertEquals("000201", result.pix().copyAndPaste());
		verifyNoInteractions(payments);
	}

	private void ownPayment(PaymentProviderType provider) {
		when(orders.findOwned(orderId, customerId)).thenReturn(Optional.of(order));
		when(queries.findById(paymentId)).thenReturn(Optional.of(new PaymentView(paymentId,
				PaymentReferenceType.ORDER, orderId, provider, PaymentStatus.PENDING, order.total(),
				"BRL", null, Instant.now(), Instant.now(), 0)));
	}
}
