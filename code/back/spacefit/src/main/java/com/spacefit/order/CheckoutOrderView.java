package com.spacefit.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Receipt for the committed, pending checkout. */
public record CheckoutOrderView(UUID orderId, String orderNumber, UUID customerId,
		UUID paymentId, UUID reservationId, BigDecimal subtotal, BigDecimal deliveryFee,
		BigDecimal total, FulfillmentType fulfillmentType, String status,
		Instant inPreparationAt, Instant shippedAt, Instant deliveredAt,
		DeliveryAcceptanceView deliveryAcceptance) {
	public CheckoutOrderView(UUID orderId, String orderNumber, UUID customerId,
			UUID paymentId, UUID reservationId, BigDecimal subtotal, BigDecimal deliveryFee,
			BigDecimal total, FulfillmentType fulfillmentType, String status,
			Instant inPreparationAt, Instant shippedAt, Instant deliveredAt) {
		this(orderId, orderNumber, customerId, paymentId, reservationId, subtotal, deliveryFee,
				total, fulfillmentType, status, inPreparationAt, shippedAt, deliveredAt, null);
	}
	public CheckoutOrderView(UUID orderId, String orderNumber, UUID customerId,
			UUID paymentId, UUID reservationId, BigDecimal subtotal, BigDecimal deliveryFee,
			BigDecimal total, FulfillmentType fulfillmentType, String status) {
		this(orderId, orderNumber, customerId, paymentId, reservationId, subtotal, deliveryFee,
				total, fulfillmentType, status, null, null, null);
	}
}
