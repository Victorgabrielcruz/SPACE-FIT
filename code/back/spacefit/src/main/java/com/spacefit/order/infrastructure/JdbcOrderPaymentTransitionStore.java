package com.spacefit.order.infrastructure;

import com.spacefit.order.application.port.OrderPaymentTransitionStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcOrderPaymentTransitionStore implements OrderPaymentTransitionStore {
	private final JdbcTemplate jdbc;

	JdbcOrderPaymentTransitionStore(JdbcTemplate jdbc) { this.jdbc = jdbc; }

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public Optional<PaymentOrder> lock(UUID orderId) {
		return jdbc.query("""
				select id, payment_id, reservation_id, total, status, payment_status
				from orders.checkout_order where id = ? for update
				""", (rs, row) -> new PaymentOrder(rs.getObject("id", UUID.class),
				rs.getObject("payment_id", UUID.class), rs.getObject("reservation_id", UUID.class),
				rs.getBigDecimal("total"), rs.getString("status"), rs.getString("payment_status")),
			orderId).stream().findFirst();
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void markPaid(UUID orderId, Instant resolvedAt) {
		update(orderId, resolvedAt, "PAID", "APPROVED");
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void markCancelled(UUID orderId, Instant resolvedAt) {
		update(orderId, resolvedAt, "CANCELLED", "REJECTED");
	}

	private void update(UUID orderId, Instant resolvedAt, String status, String paymentStatus) {
		int changed = jdbc.update("""
				update orders.checkout_order
				set status = ?, payment_status = ?, payment_resolved_at = ?,
				    updated_at = now(), version = version + 1
				where id = ? and status = 'PENDING_PAYMENT' and payment_status = 'PENDING'
				""", status, paymentStatus, Timestamp.from(resolvedAt), orderId);
		if (changed != 1) throw new IllegalStateException("Order payment state changed concurrently");
	}
}
