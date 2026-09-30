package com.spacefit.order.infrastructure;

import com.spacefit.order.CheckoutOrderView;
import com.spacefit.order.DeliveryAcceptanceView;
import com.spacefit.order.FulfillmentType;
import com.spacefit.order.application.port.CheckoutOrderStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcCheckoutOrderStore implements CheckoutOrderStore {
	private final JdbcTemplate jdbc;
	private final ObjectMapper mapper;

	JdbcCheckoutOrderStore(JdbcTemplate jdbc, ObjectMapper mapper) {
		this.jdbc = jdbc;
		this.mapper = mapper;
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void lockRequest(UUID requestId) {
		long key = 0x4f52444552000000L ^ requestId.getMostSignificantBits()
				^ Long.rotateLeft(requestId.getLeastSignificantBits(), 1);
		jdbc.queryForObject("select pg_advisory_xact_lock(?)", Object.class, key);
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public Optional<StoredCheckout> findByRequest(UUID customerId, UUID requestId) {
		return jdbc.query("""
				select id, order_number, customer_id, payment_id, reservation_id,
				       subtotal, delivery_fee, total, fulfillment_type, status, request_fingerprint,
				       in_preparation_at, shipped_at, delivered_at, delivery_acceptance
				from orders.checkout_order where customer_id = ? and request_id = ?
				""", (rs, row) -> new StoredCheckout(new CheckoutOrderView(
				rs.getObject("id", UUID.class), rs.getString("order_number"),
				rs.getObject("customer_id", UUID.class), rs.getObject("payment_id", UUID.class),
				rs.getObject("reservation_id", UUID.class), rs.getBigDecimal("subtotal"),
				rs.getBigDecimal("delivery_fee"), rs.getBigDecimal("total"),
				FulfillmentType.valueOf(rs.getString("fulfillment_type")), rs.getString("status"),
				instant(rs.getTimestamp("in_preparation_at")), instant(rs.getTimestamp("shipped_at")),
				instant(rs.getTimestamp("delivered_at")), acceptance(rs.getString("delivery_acceptance"))),
				rs.getString("request_fingerprint")), customerId, requestId).stream().findFirst();
	}

	@Override
	public Optional<CheckoutOrderView> findOwned(UUID orderId, UUID customerId) {
		return jdbc.query("""
				select id, order_number, customer_id, payment_id, reservation_id,
				       subtotal, delivery_fee, total, fulfillment_type, status,
				       in_preparation_at, shipped_at, delivered_at, delivery_acceptance
				from orders.checkout_order where id = ? and customer_id = ?
				""", (rs, row) -> new CheckoutOrderView(rs.getObject("id", UUID.class),
				rs.getString("order_number"), rs.getObject("customer_id", UUID.class),
				rs.getObject("payment_id", UUID.class), rs.getObject("reservation_id", UUID.class),
				rs.getBigDecimal("subtotal"), rs.getBigDecimal("delivery_fee"),
				rs.getBigDecimal("total"), FulfillmentType.valueOf(rs.getString("fulfillment_type")),
				rs.getString("status"), instant(rs.getTimestamp("in_preparation_at")),
				instant(rs.getTimestamp("shipped_at")), instant(rs.getTimestamp("delivered_at")),
				acceptance(rs.getString("delivery_acceptance"))),
				orderId, customerId).stream().findFirst();
	}

	private static java.time.Instant instant(java.sql.Timestamp timestamp) {
		return timestamp == null ? null : timestamp.toInstant();
	}

	private DeliveryAcceptanceView acceptance(String json) {
		return json == null ? null : mapper.readValue(json, DeliveryAcceptanceView.class);
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public String nextOrderNumber() {
		Long sequence = jdbc.queryForObject("select nextval('orders.order_number_seq')", Long.class);
		return "SF-%08d".formatted(sequence);
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void save(NewCheckout order) {
		String address = order.address() == null ? null : mapper.writeValueAsString(order.address());
		jdbc.update("""
				insert into orders.checkout_order
				(id, request_id, request_fingerprint, order_number, customer_id,
				 cart_id, cart_version, payment_id, reservation_id, fulfillment_type,
				 address_snapshot, status, subtotal, delivery_fee, total, created_at,
				 delivery_acceptance, delivery_acceptance_actor_id, delivery_acceptance_correlation_id)
				values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, cast(? as jsonb),
				        'PENDING_PAYMENT', ?, ?, ?, now(), cast(? as jsonb), ?, ?)
				""", order.orderId(), order.requestId(), order.requestFingerprint(), order.orderNumber(),
				order.customerId(), order.cartId(), order.cartVersion(), order.paymentId(),
				order.reservationId(), order.fulfillmentType().name(), address,
				order.subtotal(), order.deliveryFee(), order.total(),
				order.deliveryAcceptance() == null ? null : mapper.writeValueAsString(order.deliveryAcceptance()),
				order.deliveryAcceptance() == null ? null : order.actorId(),
				order.deliveryAcceptance() == null ? null : order.correlationId());
		for (Item item : order.items()) {
			jdbc.update("""
					insert into orders.checkout_order_item
					(order_id, cart_item_id, product_variant_id, product_id, product_name,
					 sku, quantity, unit_price, unit_cost, line_total)
					values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
					""", order.orderId(), item.cartItemId(), item.variantId(), item.productId(),
					item.productName(), item.sku(), item.quantity(), item.unitPrice(),
					item.unitCost(), item.unitPrice().multiply(java.math.BigDecimal.valueOf(item.quantity())));
		}
	}
}
