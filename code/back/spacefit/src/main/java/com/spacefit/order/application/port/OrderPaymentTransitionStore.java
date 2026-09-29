package com.spacefit.order.application.port;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Serialized state changes for Payment events; shares the Catalog transaction. */
public interface OrderPaymentTransitionStore {
	Optional<PaymentOrder> lock(UUID orderId);
	void markInPreparation(UUID orderId, Instant resolvedAt, UUID actorId, UUID correlationId);
	void markCancelled(UUID orderId, Instant resolvedAt, UUID actorId, UUID correlationId);

	record PaymentOrder(UUID orderId, UUID paymentId, UUID reservationId,
			BigDecimal total, String status, String paymentStatus) { }
}
