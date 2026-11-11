package com.spacefit.order.application;

import com.spacefit.order.*;
import com.spacefit.order.application.port.OrderFulfillmentStore;
import com.spacefit.shared.AuditApi;
import com.spacefit.shared.AuditCommand;
import com.spacefit.shared.CurrentActor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class OrderFulfillmentService {
    private final OrderFulfillmentStore orders;
    private final CurrentActor actors;
    private final AuditApi audit;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public OrderFulfillmentService(OrderFulfillmentStore orders, CurrentActor actors,
            AuditApi audit, ApplicationEventPublisher events, Clock clock) {
        this.orders = orders; this.actors = actors; this.audit = audit;
        this.events = events; this.clock = clock;
    }

    @Transactional
    public OrderFulfillmentView ship(UUID orderId, UUID correlationId) {
        return transition(orderId, correlationId, OrderLifecycle.SHIPPED);
    }

    @Transactional
    public OrderFulfillmentView deliver(UUID orderId, UUID correlationId) {
        return transition(orderId, correlationId, OrderLifecycle.DELIVERED);
    }

    private OrderFulfillmentView transition(UUID orderId, UUID correlationId, OrderLifecycle next) {
        var actor = actors.find().filter(value -> value.hasAuthority("ORDER_UPDATE_STATUS"))
                .orElseThrow(() -> new AccessDeniedException("Order fulfillment authority required"));
        Objects.requireNonNull(correlationId, "Correlation id required");
        if (orderId == null) throw new OrderNotFoundException();
        var order = orders.lock(orderId).orElseThrow(OrderNotFoundException::new);
        actor = actors.find().filter(value -> value.hasAuthority("ORDER_UPDATE_STATUS"))
                .orElseThrow(() -> new AccessDeniedException("Order fulfillment authority required"));
        var previous = OrderLifecycle.valueOf(order.status());
        // Retry is state-based: shipment stays idempotent even after delivery.
        if (next == OrderLifecycle.SHIPPED && order.shippedAt() != null
                && (previous == OrderLifecycle.SHIPPED || previous == OrderLifecycle.DELIVERED)
                || next == OrderLifecycle.DELIVERED && previous == next && order.deliveredAt() != null) {
            return order;
        }
        if (!previous.canTransitionTo(next)) throw new OrderFulfillmentConflictException();
        Instant at = clock.instant().truncatedTo(ChronoUnit.MICROS);
        Instant prerequisite = next == OrderLifecycle.SHIPPED ? order.inPreparationAt() : order.shippedAt();
        if (prerequisite == null || at.isBefore(prerequisite)) throw new OrderFulfillmentConflictException();
        orders.transition(orderId, previous, next, at, actor.userId(), correlationId);
        audit.record(new AuditCommand(actor.userId(), next == OrderLifecycle.SHIPPED
                ? "ORDER_SHIPPED" : "ORDER_DELIVERED", "ORDER", orderId.toString(), correlationId,
                Map.of("previousStatus", previous.name(), "newStatus", next.name(), "occurredAt", at.toString())));
        UUID eventId = UUID.randomUUID();
        events.publishEvent(next == OrderLifecycle.SHIPPED
                ? new OrderShippedEvent(eventId, orderId, actor.userId(), correlationId, at)
                : new OrderDeliveredEvent(eventId, orderId, actor.userId(), correlationId, at));
        return new OrderFulfillmentView(orderId, next.name(), order.inPreparationAt(),
                next == OrderLifecycle.SHIPPED ? at : order.shippedAt(),
                next == OrderLifecycle.DELIVERED ? at : null);
    }
}
