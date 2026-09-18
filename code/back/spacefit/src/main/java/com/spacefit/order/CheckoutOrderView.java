package com.spacefit.order;

import java.math.BigDecimal;
import java.util.UUID;

/** Receipt for the committed, pending checkout. */
public record CheckoutOrderView(UUID orderId, String orderNumber, UUID customerId,
		UUID paymentId, UUID reservationId, BigDecimal subtotal, BigDecimal deliveryFee,
		BigDecimal total, FulfillmentType fulfillmentType, String status) { }
