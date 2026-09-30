package com.spacefit.order.application;

import com.spacefit.catalog.CatalogInventoryApi;
import com.spacefit.catalog.CatalogReservationResult;
import com.spacefit.order.OrderLifecycle;
import com.spacefit.order.application.port.OrderPaymentTransitionStore;
import com.spacefit.payment.PaymentQueryApi;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.PaymentView;
import com.spacefit.payment.events.PaymentApprovedEvent;
import com.spacefit.payment.events.PaymentRejectedEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Resolves an Order only from committed, authoritative Payment facts. */
@Service
public class OrderPaymentEventService {
	private static final UUID SYSTEM_ACTOR = UUID.nameUUIDFromBytes(
			"spacefit:order:payment-event".getBytes(StandardCharsets.UTF_8));
	private final OrderPaymentTransitionStore orders;
	private final PaymentQueryApi payments;
	private final CatalogInventoryApi catalog;

	public OrderPaymentEventService(OrderPaymentTransitionStore orders, PaymentQueryApi payments,
			CatalogInventoryApi catalog) {
		this.orders = orders;
		this.payments = payments;
		this.catalog = catalog;
	}

	@Transactional
	public void approved(PaymentApprovedEvent event) {
		if (event.referenceType() != PaymentReferenceType.ORDER) return;
		var order = orders.lock(event.referenceId()).orElseThrow(OrderNotFoundException::new);
		PaymentView payment = payment(event.paymentId(), event.referenceId(), order.paymentId());
		if (event.amount().compareTo(order.total()) != 0
				|| payment.amount().compareTo(order.total()) != 0
				|| event.amount().compareTo(payment.amount()) != 0
				|| !event.currency().equals(payment.currency())) {
			throw new OrderPaymentAmountMismatchException();
		}
		if (payment.status() != PaymentStatus.APPROVED || event.provider() != payment.provider()) {
			throw new OrderPaymentConflictException();
		}
		OrderLifecycle status = OrderLifecycle.valueOf(order.status());
		if (paymentAlreadyApplied(status, order.paymentStatus())) return;
		if (!"PENDING".equals(order.paymentStatus())) {
			throw new OrderPaymentConflictException();
		}
		status.requireTransitionTo(OrderLifecycle.IN_PREPARATION);
		CatalogReservationResult result = catalog.consumeReservation("ORDER", order.orderId(),
				SYSTEM_ACTOR, event.correlationId());
		requireReservation(result, order, "CONSUMED");
		orders.markInPreparation(order.orderId(), event.occurredAt(), SYSTEM_ACTOR,
				event.correlationId());
	}

	@Transactional
	public void rejected(PaymentRejectedEvent event) {
		if (event.referenceType() != PaymentReferenceType.ORDER) return;
		var order = orders.lock(event.referenceId()).orElseThrow(OrderNotFoundException::new);
		PaymentView payment = payment(event.paymentId(), event.referenceId(), order.paymentId());
		if (payment.amount().compareTo(order.total()) != 0) {
			throw new OrderPaymentAmountMismatchException();
		}
		if (payment.status() != PaymentStatus.REJECTED || event.provider() != payment.provider()) {
			throw new OrderPaymentConflictException();
		}
		if ("CANCELLED".equals(order.status()) && "REJECTED".equals(order.paymentStatus())) return;
		if (!"PENDING".equals(order.paymentStatus())) {
			throw new OrderPaymentConflictException();
		}
		OrderLifecycle.valueOf(order.status()).requireTransitionTo(OrderLifecycle.CANCELLED);
		CatalogReservationResult result = catalog.releaseReservation("ORDER", order.orderId(),
				SYSTEM_ACTOR, event.correlationId());
		requireReservation(result, order, "RELEASED");
		orders.markCancelled(order.orderId(), event.occurredAt(), SYSTEM_ACTOR,
				event.correlationId());
	}

	private static boolean paymentAlreadyApplied(OrderLifecycle status, String paymentStatus) {
		// Historical PAID is a read/replay compatibility case, not a target for new Orders.
		return "APPROVED".equals(paymentStatus) && (status == OrderLifecycle.PAID
				|| status == OrderLifecycle.IN_PREPARATION || status == OrderLifecycle.SHIPPED
				|| status == OrderLifecycle.DELIVERED || status == OrderLifecycle.CANCELLED);
	}

	private PaymentView payment(UUID paymentId, UUID orderId, UUID expectedPaymentId) {
		PaymentView payment = payments.findById(paymentId).orElseThrow(OrderPaymentConflictException::new);
		if (!expectedPaymentId.equals(paymentId) || !paymentId.equals(payment.paymentId())
				|| payment.referenceType() != PaymentReferenceType.ORDER
				|| !orderId.equals(payment.referenceId()) || !"BRL".equals(payment.currency())) {
			throw new OrderPaymentConflictException();
		}
		return payment;
	}

	private static void requireReservation(CatalogReservationResult result,
			OrderPaymentTransitionStore.PaymentOrder order, String expectedStatus) {
		if (result == null || !order.reservationId().equals(result.reservationId())
				|| !"ORDER".equals(result.referenceType())
				|| !order.orderId().equals(result.referenceId())
				|| !expectedStatus.equals(result.status())) {
			throw new OrderPaymentConflictException();
		}
	}
}
