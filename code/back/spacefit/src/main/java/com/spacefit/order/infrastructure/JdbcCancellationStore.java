package com.spacefit.order.infrastructure;

import com.spacefit.order.application.port.CancellationStore;
import com.spacefit.order.domain.CancellationProcess;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcCancellationStore implements CancellationStore {
    private static final RowMapper<CancellationProcess> PROCESS=(rs,row)->new CancellationProcess(
            rs.getObject("id",UUID.class),rs.getObject("order_id",UUID.class),
            rs.getObject("requested_by",UUID.class),rs.getTimestamp("requested_at").toInstant(),
            rs.getObject("correlation_id",UUID.class));
    private final JdbcTemplate jdbc;
    JdbcCancellationStore(JdbcTemplate jdbc) { this.jdbc=jdbc; }

    @Override @Transactional(propagation=Propagation.MANDATORY)
    public Optional<LockedOrder> lockOwned(UUID id,UUID customer) {
        return jdbc.query("""
                select status,payment_status,legacy_lifecycle from orders.checkout_order
                where id=? and customer_id=? for update
                """,(rs,row)->new LockedOrder(rs.getString(1),rs.getString(2),rs.getBoolean(3)),id,customer)
                .stream().findFirst();
    }
    @Override
    public Optional<CancellationProcess> findOwned(UUID id,UUID customer) {
        return jdbc.query("""
                select c.* from orders.cancellation_process c
                join orders.checkout_order o on o.id=c.order_id where o.id=? and o.customer_id=?
                """,PROCESS,id,customer).stream().findFirst();
    }
    @Override public Optional<CancellationProcess> findByOrder(UUID id) {
        return jdbc.query("select * from orders.cancellation_process where order_id=?",PROCESS,id)
                .stream().findFirst();
    }
    @Override @Transactional(propagation=Propagation.MANDATORY)
    public void insert(CancellationProcess p) {
        jdbc.update("""
                insert into orders.cancellation_process(id,order_id,requested_by,requested_at,correlation_id)
                values (?,?,?,?,?)
                """,p.id(),p.orderId(),p.requestedBy(),Timestamp.from(p.requestedAt()),p.correlationId());
    }
}
