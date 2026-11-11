package com.spacefit.order.infrastructure;

import com.spacefit.order.application.port.CancellationStore;
import com.spacefit.order.domain.CancellationProcess;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.sql.Timestamp;
import java.time.Instant;
import com.spacefit.order.application.CancellationConflictException;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcCancellationStore implements CancellationStore {
    private static final RowMapper<CancellationProcess> PROCESS=(rs,row)->new CancellationProcess(
            rs.getObject("id",UUID.class),rs.getObject("order_id",UUID.class),
            rs.getObject("requested_by",UUID.class),rs.getTimestamp("requested_at").toInstant(),
            rs.getObject("correlation_id",UUID.class),
            rs.getTimestamp("confirmed_at") == null ? null : rs.getTimestamp("confirmed_at").toInstant());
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
                select c.*,d.confirmed_at from orders.cancellation_process c
                left join orders.cancellation_decision d on d.cancellation_id=c.id
                join orders.checkout_order o on o.id=c.order_id where o.id=? and o.customer_id=?
                """,PROCESS,id,customer).stream().findFirst();
    }
    @Override public Optional<CancellationProcess> findByOrder(UUID id) {
        return jdbc.query("select c.*,d.confirmed_at from orders.cancellation_process c left join orders.cancellation_decision d on d.cancellation_id=c.id where c.order_id=?",PROCESS,id)
                .stream().findFirst();
    }
    @Override @Transactional(propagation=Propagation.MANDATORY)
    public void insert(CancellationProcess p) {
        jdbc.update("""
                insert into orders.cancellation_process(id,order_id,requested_by,requested_at,correlation_id)
                values (?,?,?,?,?)
                """,p.id(),p.orderId(),p.requestedBy(),Timestamp.from(p.requestedAt()),p.correlationId());
    }
    @Override @Transactional(propagation=Propagation.MANDATORY)
    public void confirm(CancellationProcess process, Instant at, UUID actorId, UUID correlationId) {
        if (at.isBefore(process.requestedAt())) throw new CancellationConflictException();
        if (jdbc.update("""
                update orders.checkout_order set status='CANCELLED',cancelled_at=?,cancelled_actor_id=?,
                cancelled_correlation_id=?,updated_at=now(),version=version+1
                where id=? and status='IN_PREPARATION' and payment_status='APPROVED' and not legacy_lifecycle
                  and shipped_at is null and cancelled_at is null and in_preparation_at<=?
                """,Timestamp.from(at),actorId,correlationId,process.orderId(),Timestamp.from(at)) != 1) {
            throw new CancellationConflictException();
        }
        // The immutable decision is the recoverable causal obligation for subsequent Tasks.
        jdbc.update("""
                insert into orders.cancellation_decision(cancellation_id,confirmed_at,confirmed_by,correlation_id)
                values(?,?,?,?)
                """,process.id(),Timestamp.from(at),actorId,correlationId);
    }
}
