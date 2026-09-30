package com.spacefit.order.infrastructure;

import com.spacefit.order.OrderFulfillmentView;
import com.spacefit.order.OrderLifecycle;
import com.spacefit.order.application.OrderFulfillmentConflictException;
import com.spacefit.order.application.port.OrderFulfillmentStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcOrderFulfillmentStore implements OrderFulfillmentStore {
    private final JdbcTemplate jdbc;
    JdbcOrderFulfillmentStore(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<OrderFulfillmentView> lock(UUID orderId) {
        return jdbc.query("""
                select id, status, in_preparation_at, shipped_at, delivered_at
                from orders.checkout_order where id = ? for update
                """, (rs, row) -> new OrderFulfillmentView(rs.getObject("id", UUID.class),
                rs.getString("status"), instant(rs.getTimestamp("in_preparation_at")),
                instant(rs.getTimestamp("shipped_at")), instant(rs.getTimestamp("delivered_at"))),
                orderId).stream().findFirst();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void transition(UUID orderId, OrderLifecycle previous, OrderLifecycle next,
            Instant occurredAt, UUID actorId, UUID correlationId) {
        // Only fixed SQL is selected; request input never becomes an SQL identifier.
        String sql = switch (next) {
            case SHIPPED -> """
                    update orders.checkout_order set status = 'SHIPPED',
                    shipped_at = ?, shipped_actor_id = ?, shipped_correlation_id = ?,
                    updated_at = now(), version = version + 1
                    where id = ? and status = 'IN_PREPARATION' and not legacy_lifecycle
                      and payment_status = 'APPROVED' and shipped_at is null
                    """;
            case DELIVERED -> """
                    update orders.checkout_order set status = 'DELIVERED',
                    delivered_at = ?, delivered_actor_id = ?, delivered_correlation_id = ?,
                    updated_at = now(), version = version + 1
                    where id = ? and status = 'SHIPPED' and not legacy_lifecycle
                      and payment_status = 'APPROVED' and delivered_at is null
                    """;
            default -> throw new OrderFulfillmentConflictException();
        };
        if (previous != (next == OrderLifecycle.SHIPPED
                ? OrderLifecycle.IN_PREPARATION : OrderLifecycle.SHIPPED)) {
            throw new OrderFulfillmentConflictException();
        }
        if (jdbc.update(sql, Timestamp.from(occurredAt), actorId, correlationId, orderId) != 1) {
            throw new OrderFulfillmentConflictException();
        }
    }

    private static Instant instant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}
