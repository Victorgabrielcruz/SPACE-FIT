package com.spacefit.order.api;

import com.spacefit.order.application.OrderPaymentService;
import com.spacefit.payment.PaymentAttemptAcceptedView;
import com.spacefit.payment.PaymentAttemptMethod;
import com.spacefit.payment.PaymentAttemptState;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentCustomer;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

/** Customer-facing Order endpoints. Payment credentials are never returned. */
@RestController
@RequestMapping("/api/v1/orders")
public class OrderPaymentController {
	private final OrderPaymentService service;
	private final CurrentCustomer currentCustomer;
	private final CorrelationContext correlation;
	private final ObjectMapper mapper;

	public OrderPaymentController(OrderPaymentService service, CurrentCustomer currentCustomer,
			CorrelationContext correlation, ObjectMapper mapper) {
		this.service = service;
		this.currentCustomer = currentCustomer;
		this.correlation = correlation;
		this.mapper = mapper;
	}

	@PostMapping("/{orderId}/payment-attempts")
	@PreAuthorize("hasAuthority('ORDER_CREATE')")
	public ResponseEntity<AttemptAcceptedResponse> createAttempt(@PathVariable UUID orderId,
			@RequestBody JsonNode body) {
		AttemptRequest request = AttemptRequest.parse(body, mapper);
		byte[] instruction = request.instruction();
		try {
			PaymentAttemptAcceptedView accepted = service.queue(orderId, customerId(),
					request.clientRequestId(), request.method(), instruction, correlation.correlationId());
			return ResponseEntity.accepted().cacheControl(CacheControl.noStore())
					.body(new AttemptAcceptedResponse(orderId, accepted.paymentId(),
							accepted.attemptId(), accepted.status(), accepted.statusUrl()));
		} finally {
			if (instruction != null) Arrays.fill(instruction, (byte) 0);
		}
	}

	@GetMapping("/{orderId}")
	@PreAuthorize("hasAuthority('ORDER_READ_OWN')")
	public ResponseEntity<OrderPaymentResponse> get(@PathVariable UUID orderId) {
		OrderPaymentService.OrderPaymentSnapshot snapshot = service.get(orderId, customerId());
		var order = snapshot.order();
		var payment = snapshot.payment();
		var attempt = snapshot.attempt();
		var pix = snapshot.pix();
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(new OrderPaymentResponse(order.orderId(), order.orderNumber(), order.status(),
						order.total(), payment.currency(), payment.paymentId(), payment.provider().name(),
						payment.status().name(), order.inPreparationAt(), order.shippedAt(), order.deliveredAt(),
						order.deliveryAcceptance(),
						attempt == null ? null : new AttemptResponse(attempt.attemptId(),
								attempt.method(), attempt.status(), attempt.failureCode(),
								attempt.expiresAt(), attempt.lastUpdatedAt(),
								pix == null ? null : new PixResponse(pix.qrCodeBase64(),
										pix.copyAndPaste(), pix.ticketUrl(), pix.expiresAt()))));
	}

	private UUID customerId() {
		return currentCustomer.findCustomerId().orElseThrow(UnauthenticatedOrderException::new);
	}

	public record AttemptAcceptedResponse(UUID orderId, UUID paymentId, UUID attemptId,
			PaymentAttemptState status, String statusUrl) { }
	public record OrderPaymentResponse(UUID orderId, String orderNumber, String orderStatus,
			BigDecimal total, String currency, UUID paymentId, String paymentProvider, String paymentStatus,
			Instant inPreparationAt, Instant shippedAt, Instant deliveredAt,
			com.spacefit.order.DeliveryAcceptanceView deliveryAcceptance, AttemptResponse attempt) { }
	public record AttemptResponse(UUID attemptId, PaymentAttemptMethod method, PaymentAttemptState status,
			String failureCode, Instant expiresAt, Instant lastUpdatedAt, PixResponse pix) { }
	public record PixResponse(String qrCodeBase64, String copyAndPaste, String ticketUrl,
			Instant expiresAt) { }
}
