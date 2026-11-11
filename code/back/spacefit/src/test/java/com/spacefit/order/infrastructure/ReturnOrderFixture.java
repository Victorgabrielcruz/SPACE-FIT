package com.spacefit.order.infrastructure;

import com.spacefit.order.application.port.ReturnStore.RequestedItem;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class ReturnOrderFixture {
    private ReturnOrderFixture() {}

    static Fixture insert(JdbcTemplate jdbc, boolean delivered, long... quantities) {
        UUID id = UUID.randomUUID();
        UUID customer = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO orders.checkout_order
                    (id, request_id, request_fingerprint, order_number, customer_id, cart_id, cart_version,
                     payment_id, reservation_id, fulfillment_type, status, subtotal, delivery_fee, total, created_at,
                     payment_status, payment_resolved_at, in_preparation_at, in_preparation_actor_id, in_preparation_correlation_id,
                     shipped_at, shipped_actor_id, shipped_correlation_id, delivered_at, delivered_actor_id, delivered_correlation_id)
                VALUES (?, ?, ?, ?, ?, ?, 0, ?, ?, 'PICKUP', ?, 10, 0, 10, now() - interval '4 minutes',
                        'APPROVED', now() - interval '3 minutes', now() - interval '3 minutes', ?, ?,
                        CASE WHEN ? THEN now() - interval '2 minutes' END, ?, ?, CASE WHEN ? THEN now() - interval '1 minute' END, ?, ?)
                """, id, UUID.randomUUID(), "0".repeat(64), "SF-%08d".formatted(jdbc.queryForObject(
                "SELECT nextval('orders.order_number_seq')", Long.class)), customer, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                delivered ? "DELIVERED" : "IN_PREPARATION", actor, UUID.randomUUID(), delivered,
                delivered ? actor : null, delivered ? UUID.randomUUID() : null, delivered,
                delivered ? actor : null, delivered ? UUID.randomUUID() : null);
        List<UUID> items = new ArrayList<>();
        for (long quantity : quantities) {
            UUID item = UUID.randomUUID();
            jdbc.update("""
                    INSERT INTO orders.checkout_order_item(order_id, cart_item_id, product_variant_id, product_id,
                           product_name, sku, quantity, unit_price, unit_cost, line_total)
                    VALUES (?, ?, ?, ?, 'Synthetic product', 'SYNTHETIC', ?, 1, 0, ?)
                    """, id, item, UUID.randomUUID(), UUID.randomUUID(), quantity, quantity);
            items.add(item);
        }
        return new Fixture(id, customer, List.copyOf(items));
    }

    record Fixture(UUID id, UUID customerId, List<UUID> items) {
        RequestedItem request(int index, long quantity) { return new RequestedItem(items.get(index), quantity); }
    }
}
