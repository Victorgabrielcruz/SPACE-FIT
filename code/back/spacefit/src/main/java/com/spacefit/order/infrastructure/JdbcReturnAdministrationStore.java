package com.spacefit.order.infrastructure;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.spacefit.order.application.ReturnConflictException;
import com.spacefit.order.application.ReturnNotFoundException;
import com.spacefit.order.application.port.ReturnAdministrationStore;
import com.spacefit.order.domain.ReturnOperation;
import com.spacefit.order.domain.ReturnOperation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcReturnAdministrationStore implements ReturnAdministrationStore {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final RowMapper<ReturnOperation> operation;

    JdbcReturnAdministrationStore(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
        operation = (rows, row) -> {
            try {
                return new ReturnOperation(rows.getLong("sequence"), mapper.readValue(rows.getString("command"), Command.class),
                        rows.getObject("actor_id", UUID.class), rows.getObject("correlation_id", UUID.class),
                        rows.getTimestamp("recorded_at").toInstant(),
                        new Revision(rows.getLong("transition_after"), rows.getLong("sequence")));
            } catch (JacksonException failure) {
                throw new IllegalStateException("Cannot read persisted Return command", failure);
            }
        };
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockOrder(UUID orderId) {
        if (!"read committed".equals(jdbc.queryForObject("SELECT current_setting('transaction_isolation')", String.class))) {
            throw new IllegalStateException("Return administration requires READ COMMITTED");
        }
        if (jdbc.query("SELECT id FROM orders.checkout_order WHERE id = ? FOR UPDATE",
                (rows, row) -> rows.getObject(1, UUID.class), orderId).isEmpty()) throw new ReturnNotFoundException();
    }

    @Override
    public Revision revision(UUID orderId) {
        return jdbc.queryForObject("""
                SELECT COALESCE((SELECT MAX(t.id) FROM orders.return_transition t
                    JOIN orders.return_process p ON p.id = t.return_id WHERE p.order_id = ?), 0),
                    COALESCE((SELECT MAX(sequence) FROM orders.return_admin_operation WHERE order_id = ?), 0)
                """, (rows, row) -> new Revision(rows.getLong(1), rows.getLong(2)), orderId, orderId);
    }

    @Override
    public Optional<ReturnOperation> find(UUID commandId) {
        return jdbc.query("SELECT * FROM orders.return_admin_operation WHERE id = ?", operation, commandId).stream().findFirst();
    }

    @Override
    public Optional<ReturnOperation> latest(UUID returnId, UUID itemId, Action action) {
        return jdbc.query("""
                SELECT * FROM orders.return_admin_operation WHERE return_id = ? AND return_item_id = ? AND action = ?
                ORDER BY sequence DESC LIMIT 1
                """, operation, returnId, itemId, action.name()).stream().findFirst();
    }

    @Override
    public List<ReturnOperation> page(UUID orderId, long after) {
        return jdbc.query("SELECT * FROM orders.return_admin_operation WHERE order_id = ? AND sequence > ? ORDER BY sequence LIMIT 100",
                operation, orderId, after);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void receive(UUID returnId, UUID itemId) {
        if (jdbc.update("UPDATE orders.return_item SET status = 'RECEIVED' WHERE return_id = ? AND id = ? AND status = 'AWAITING_RETURN'",
                returnId, itemId) != 1) throw new ReturnConflictException("Return item is not awaiting receipt");
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public ReturnOperation append(Command command, UUID actorId, UUID correlationId) {
        String encoded;
        try { encoded = mapper.writeValueAsString(command); }
        catch (JacksonException failure) { throw new IllegalStateException("Cannot encode Return command", failure); }
        String prerequisiteAction = switch (command.action()) {
            case INSPECT -> "RECEIVE";
            case RESOLVE -> "INSPECT";
            default -> null;
        };
        try {
            jdbc.update("""
                INSERT INTO orders.return_admin_operation(id, order_id, return_id, return_item_id, action, result, reason,
                    arrival_link, evidence_id, prerequisite_id, prerequisite_action, actor_id, correlation_id, transition_after, command)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb)
                """, command.id(), command.orderId(), command.returnId(), command.itemId(), command.action().name(), command.result(), command.reason(),
                command.arrivalLink() == null ? null : command.arrivalLink().name(), command.evidenceId(), command.prerequisiteId(),
                prerequisiteAction, actorId, correlationId, revision(command.orderId()).transitions(), encoded);
        } catch (DuplicateKeyException conflict) {
            throw new ReturnConflictException("Return command identity or receipt already exists");
        }
        return find(command.id()).orElseThrow();
    }
}
