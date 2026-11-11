package com.spacefit.order.infrastructure;

import com.spacefit.order.application.ReturnConflictException;
import com.spacefit.order.application.port.ReturnStore;
import com.spacefit.order.domain.ReturnProcess;
import com.spacefit.order.domain.ReturnProcess.Category;
import com.spacefit.order.domain.ReturnProcess.Item;
import com.spacefit.order.domain.ReturnProcess.ItemStatus;
import com.spacefit.order.domain.ReturnProcess.Status;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcReturnStore implements ReturnStore {
    private final JdbcTemplate jdbc;

    JdbcReturnStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ReturnProcess> find(UUID orderId, UUID returnId) {
        return jdbc.query("""
                SELECT p.id, p.category, p.status, p.requested_by, p.requested_at,
                       i.id AS item_id, i.order_item_id, i.quantity, i.status AS item_status
                FROM orders.return_process p JOIN orders.return_item i ON i.return_id = p.id
                WHERE p.order_id = ? AND p.id = ? ORDER BY i.order_item_id
                """, rows -> {
            if (!rows.next()) return Optional.empty();
            var category = Category.valueOf(rows.getString("category"));
            var status = Status.valueOf(rows.getString("status"));
            var requester = rows.getObject("requested_by", UUID.class);
            var requestedAt = rows.getTimestamp("requested_at").toInstant();
            List<Item> items = new ArrayList<>();
            do {
                items.add(new Item(rows.getObject("item_id", UUID.class), rows.getObject("order_item_id", UUID.class),
                        rows.getLong("quantity"), ItemStatus.valueOf(rows.getString("item_status"))));
            } while (rows.next());
            return Optional.of(new ReturnProcess(returnId, orderId, category, status, requester, requestedAt, items));
        }, orderId, returnId);
    }

    @Override
    @Transactional
    public ReturnProcess open(UUID orderId, UUID returnId, UUID customerId, Category category,
                              List<RequestedItem> items, Transition request) {
        Objects.requireNonNull(returnId);
        Objects.requireNonNull(category);
        var requestedItems = List.copyOf(items);
        if (requestedItems.isEmpty()
                || requestedItems.stream().map(RequestedItem::orderItemId).distinct().count() != requestedItems.size()) {
            throw new IllegalArgumentException("Return must contain distinct order items");
        }
        requireOwner(lockDeliveredOrder(orderId), customerId);
        var existing = find(orderId, returnId);
        if (existing.isPresent()) {
            var process = existing.get();
            var originalItems = process.items().stream().map(item -> new RequestedItem(item.orderItemId(), item.quantity())).toList();
            if (process.category() != category || originalItems.size() != requestedItems.size()
                    || !originalItems.containsAll(requestedItems)) {
                throw new ReturnConflictException("Return request identity already has different contents");
            }
            return process;
        }
        requestedItems.forEach(item -> requireAvailable(orderId, item.orderItemId(), item.quantity()));
        jdbc.update("""
                INSERT INTO orders.return_process(id, order_id, category, status, requested_by, requested_at)
                VALUES (?, ?, ?, 'REQUESTED', ?, clock_timestamp())
                """, returnId, orderId, category.name(), request.actorId());
        for (var item : requestedItems) {
            jdbc.update("""
                    INSERT INTO orders.return_item(id, return_id, order_id, order_item_id, quantity, status)
                    VALUES (?, ?, ?, ?, ?, 'REQUESTED')
                    """, UUID.randomUUID(), returnId, orderId, item.orderItemId(), item.quantity());
        }
        append(returnId, null, "REQUESTED", request, null);
        return requireReturn(orderId, returnId);
    }

    @Override
    @Transactional
    public ReturnProcess review(UUID orderId, UUID returnId, UUID reasonId, Transition transition) {
        Objects.requireNonNull(reasonId);
        lockDeliveredOrder(orderId);
        var process = requireReturn(orderId, returnId);
        var recorded = jdbc.query("""
                SELECT actor_id, evidence_id FROM orders.return_transition
                WHERE return_id = ? AND kind = 'REVIEW_STARTED' AND correlation_id = ?
                """, (rows, row) -> transition.actorId().equals(rows.getObject(1, UUID.class))
                        && reasonId.equals(rows.getObject(2, UUID.class)), returnId, transition.correlationId());
        if (!recorded.isEmpty()) {
            if (!recorded.getFirst()) throw new ReturnConflictException("Review identity already has different contents");
            return process;
        }
        return applyReview(process, reasonId, transition);
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public ReturnProcess startReview(UUID orderId, UUID returnId, UUID reasonId, Transition transition) {
        Objects.requireNonNull(reasonId);
        lockDeliveredOrder(orderId);
        return applyReview(requireReturn(orderId, returnId), reasonId, transition);
    }

    private ReturnProcess applyReview(ReturnProcess process, UUID reasonId, Transition transition) {
        if (process.status() == Status.UNDER_REVIEW || process.status() == Status.WITHDRAWN) {
            throw new ReturnConflictException("Return cannot start a new review in its current state");
        }
        if (process.items().stream().anyMatch(item -> item.status() == ItemStatus.RECEIVED)) {
            throw new ReturnConflictException("Pre-receipt review cannot start after receipt");
        }
        setStatus(process.id(), Status.UNDER_REVIEW);
        append(process.id(), null, "REVIEW_STARTED", transition, reasonId);
        return requireReturn(process.orderId(), process.id());
    }

    @Override
    @Transactional
    public ReturnProcess authorize(UUID orderId, UUID returnId, Transition transition) {
        lockDeliveredOrder(orderId);
        var process = requireActiveReturn(orderId, returnId);
        var uncommitted = process.items().stream().filter(item -> item.status() == ItemStatus.REQUESTED).toList();
        if (uncommitted.isEmpty()) return process;
        uncommitted.forEach(item -> requireAvailable(orderId, item.orderItemId(), item.quantity()));
        jdbc.update("UPDATE orders.return_item SET status = 'AWAITING_RETURN' WHERE return_id = ? AND status = 'REQUESTED'",
                returnId);
        setStatus(returnId, Status.AWAITING_RETURN);
        append(returnId, null, "AUTHORIZED", transition, null);
        return requireReturn(orderId, returnId);
    }

    @Override
    @Transactional
    public ReturnProcess withdrawItem(UUID orderId, UUID returnId, UUID itemId, UUID customerId,
                                      Map<UUID, PhysicalEvidence> evidenceByItem, Transition transition) {
        var evidence = Map.copyOf(evidenceByItem);
        requireOwner(lockDeliveredOrder(orderId), customerId);
        var process = requireReturn(orderId, returnId);
        var item = process.items().stream().filter(candidate -> candidate.id().equals(itemId)).findFirst()
                .orElseThrow(() -> new ReturnConflictException("Item does not belong to this Return"));
        if (item.status() == ItemStatus.WITHDRAWN) return process;
        requirePhysicalAbsence(process, item, evidence.get(itemId));
        writeWithdrawal(returnId, itemId, evidence.get(itemId), transition);
        if (process.items().stream().allMatch(other -> other.id().equals(itemId) || other.status() == ItemStatus.WITHDRAWN)) {
            if (process.items().stream().allMatch(other -> verifiesPhysicalAbsence(process, other, evidence.get(other.id())))) {
                closeWithdrawal(process, evidence, transition);
            } else {
                setStatus(returnId, Status.UNDER_REVIEW);
                append(returnId, null, "WITHDRAWAL_REVIEW", transition, null);
            }
        }
        return requireReturn(orderId, returnId);
    }

    @Override
    @Transactional
    public ReturnProcess withdraw(UUID orderId, UUID returnId, UUID customerId, Map<UUID, PhysicalEvidence> evidenceByItem,
                                  Transition transition) {
        var evidence = Map.copyOf(evidenceByItem);
        requireOwner(lockDeliveredOrder(orderId), customerId);
        var process = requireReturn(orderId, returnId);
        if (process.status() == Status.WITHDRAWN) return process;
        var remaining = process.items().stream().filter(item -> item.status() != ItemStatus.WITHDRAWN).toList();
        process.items().forEach(item -> requirePhysicalAbsence(process, item, evidence.get(item.id())));
        remaining.forEach(item -> writeWithdrawal(returnId, item.id(), evidence.get(item.id()), transition));
        closeWithdrawal(process, evidence, transition);
        return requireReturn(orderId, returnId);
    }

    private void requirePhysicalAbsence(ReturnProcess process, Item item, PhysicalEvidence evidence) {
        if (!verifiesPhysicalAbsence(process, item, evidence)) {
            throw new ReturnConflictException("Return item withdrawal requires verified physical absence");
        }
    }

    private boolean verifiesPhysicalAbsence(ReturnProcess process, Item item, PhysicalEvidence evidence) {
        return item.status() != ItemStatus.RECEIVED && evidence != null && item.id().equals(evidence.itemId())
                && evidence.finding() == PhysicalFinding.ABSENCE_VERIFIED
                && !Boolean.TRUE.equals(jdbc.queryForObject("""
                    SELECT EXISTS (SELECT 1 FROM orders.return_admin_operation
                    WHERE order_id = ? AND action = 'REPORT_ARRIVAL' AND (
                        (arrival_link = 'CONFIRMED' AND return_id = ? AND return_item_id = ?)
                        OR (arrival_link = 'UNCERTAIN' AND (return_id IS NULL OR return_id = ?))))
                    """, Boolean.class, process.orderId(), process.id(), item.id(), process.id()));
    }

    private void writeWithdrawal(UUID returnId, UUID itemId, PhysicalEvidence evidence, Transition transition) {
        jdbc.update("UPDATE orders.return_item SET status = 'WITHDRAWN' WHERE return_id = ? AND id = ?", returnId, itemId);
        append(returnId, itemId, "ITEM_WITHDRAWN", transition, evidence.id());
    }

    private void closeWithdrawal(ReturnProcess process, Map<UUID, PhysicalEvidence> evidence, Transition transition) {
        process.items().stream().filter(item -> item.status() == ItemStatus.WITHDRAWN)
                .forEach(item -> append(process.id(), item.id(), "WITHDRAWAL_VERIFIED", transition, evidence.get(item.id()).id()));
        setStatus(process.id(), Status.WITHDRAWN);
        append(process.id(), null, "WITHDRAWN", transition, null);
    }

    private UUID lockDeliveredOrder(UUID orderId) {
        return jdbc.query("""
                SELECT customer_id FROM orders.checkout_order
                WHERE id = ? AND status = 'DELIVERED' AND delivered_at IS NOT NULL AND NOT legacy_lifecycle
                FOR UPDATE
                """, (rows, row) -> rows.getObject(1, UUID.class), orderId).stream().findFirst()
                .orElseThrow(() -> new ReturnConflictException("Order delivery is not established"));
    }

    private static void requireOwner(UUID ownerId, UUID customerId) {
        if (!ownerId.equals(customerId)) throw new ReturnConflictException("Order ownership does not match");
    }

    private void requireAvailable(UUID orderId, UUID orderItemId, long quantity) {
        boolean available = jdbc.query("""
                SELECT i.quantity >= ? + COALESCE((
                    SELECT SUM(r.quantity) FROM orders.return_item r
                    WHERE r.order_id = i.order_id AND r.order_item_id = i.cart_item_id
                      AND r.status IN ('AWAITING_RETURN', 'RECEIVED')
                ), 0)
                FROM orders.checkout_order_item i WHERE i.order_id = ? AND i.cart_item_id = ?
                """, (rows, row) -> rows.getBoolean(1), quantity, orderId, orderItemId).stream().findFirst().orElse(false);
        if (!available) throw new ReturnConflictException("Return item quantity exceeds eligibility");
    }

    private ReturnProcess requireReturn(UUID orderId, UUID returnId) {
        return find(orderId, returnId).orElseThrow(() -> new ReturnConflictException("Return does not belong to this Order"));
    }

    private ReturnProcess requireActiveReturn(UUID orderId, UUID returnId) {
        var process = requireReturn(orderId, returnId);
        if (process.status() == Status.WITHDRAWN) throw new ReturnConflictException("Return was withdrawn");
        return process;
    }

    private void setStatus(UUID returnId, Status status) {
        jdbc.update("UPDATE orders.return_process SET status = ? WHERE id = ?", status.name(), returnId);
    }

    private void append(UUID returnId, UUID itemId, String kind, Transition transition, UUID evidenceId) {
        jdbc.update("""
                INSERT INTO orders.return_transition(return_id, return_item_id, kind, actor_id, correlation_id, recorded_at, evidence_id)
                VALUES (?, ?, ?, ?, ?, clock_timestamp(), ?)
                """, returnId, itemId, kind, transition.actorId(), transition.correlationId(), evidenceId);
    }
}
