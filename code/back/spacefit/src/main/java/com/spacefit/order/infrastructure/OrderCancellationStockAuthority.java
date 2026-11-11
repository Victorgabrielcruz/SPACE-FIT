package com.spacefit.order.infrastructure;

import com.spacefit.catalog.CancellationStockAuthority;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;
import java.util.UUID;

/** Reads only Order-owned data. The Order row lock is retained until Catalog commits. */
@Repository
class OrderCancellationStockAuthority implements CancellationStockAuthority {
    private final JdbcTemplate jdbc;
    OrderCancellationStockAuthority(JdbcTemplate jdbc) { this.jdbc=jdbc; }

    @Override @Transactional(propagation=Propagation.MANDATORY)
    public Optional<Cause> lockConfirmed(UUID orderId, UUID cancellationId) {
        if (orderId==null || cancellationId==null) return Optional.empty();
        // Lock the canonical root before reading the authoritative immutable decision/items.
        var locked=jdbc.query("select id from orders.checkout_order where id=? for update",
                (rs,row)->rs.getObject(1,UUID.class),orderId);
        if (locked.isEmpty()) return Optional.empty();
        return jdbc.query("""
                select o.id,o.reservation_id,d.confirmed_by,d.confirmed_at
                from orders.checkout_order o
                join orders.cancellation_process c on c.order_id=o.id
                join orders.cancellation_decision d on d.cancellation_id=c.id
                where o.id=? and c.id=? and o.status='CANCELLED' and o.payment_status='APPROVED'
                  and not o.legacy_lifecycle and o.shipped_at is null and o.delivered_at is null
                  and o.cancelled_at=d.confirmed_at and o.cancelled_actor_id=d.confirmed_by
                  and o.cancelled_correlation_id=d.correlation_id and d.confirmed_at>=c.requested_at
                """,(rs,row)->new Cause(orderId,cancellationId,rs.getObject("reservation_id",UUID.class),
                rs.getObject("confirmed_by",UUID.class),rs.getTimestamp("confirmed_at").toInstant(),
                jdbc.query("""
                        select product_variant_id,quantity from orders.checkout_order_item
                        where order_id=? order by product_variant_id
                        """,(item,index)->new Item(item.getObject(1,UUID.class),item.getLong(2)),orderId)),
                orderId,cancellationId).stream().findFirst();
    }
}
