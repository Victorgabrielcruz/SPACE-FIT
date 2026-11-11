package com.spacefit.order.application;

import com.spacefit.order.CancellationView;
import com.spacefit.order.application.port.CancellationStore;
import com.spacefit.order.domain.CancellationProcess;
import com.spacefit.shared.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class CancellationService {
    private final CancellationStore store;
    private final CurrentActor actors;
    private final CurrentCustomer customers;
    private final AuditApi audit;
    private final Clock clock;

    public CancellationService(CancellationStore store, CurrentActor actors, CurrentCustomer customers,
            AuditApi audit, Clock clock) {
        this.store=store; this.actors=actors; this.customers=customers; this.audit=audit; this.clock=clock;
    }

    @Transactional
    public CancellationView request(UUID orderId, UUID correlationId) {
        var actor=actor("ORDER_CANCEL_OWN");
        UUID customerId=customer();
        Objects.requireNonNull(correlationId, "Correlation id required");
        // Order first; ownership and eligibility are read again under the row lock.
        var order=store.lockOwned(orderId,customerId).orElseThrow(OrderNotFoundException::new);
        var existing=store.findByOrder(orderId);
        if(existing.isPresent()) return existing.get().view();
        if(!order.acceptsIntention()) throw new CancellationConflictException();
        var process=new CancellationProcess(UUID.randomUUID(),orderId,actor.userId(),
                clock.instant().truncatedTo(ChronoUnit.MICROS),correlationId);
        store.insert(process);
        audit.record(new AuditCommand(actor.userId(),"CANCELLATION_REQUESTED","CANCELLATION",
                process.id().toString(),correlationId,Map.of("orderId",orderId.toString())));
        return process.view();
    }

    @Transactional
    public CancellationView confirm(UUID orderId, UUID correlationId) {
        var actor=actor("ORDER_CANCEL_OWN");
        UUID customerId=customer();
        Objects.requireNonNull(correlationId, "Correlation id required");
        var order=store.lockOwned(orderId,customerId).orElseThrow(OrderNotFoundException::new);
        // Do not trust authority or identity captured before waiting for the Order lock.
        actor=actor("ORDER_CANCEL_OWN");
        if (!customerId.equals(customer())) throw new AccessDeniedException("Customer identity changed");
        var existing=store.findByOrder(orderId);
        if (existing.isPresent() && existing.get().confirmedAt()!=null) {
            if (!"CANCELLED".equals(order.status())) throw new CancellationConflictException();
            return existing.get().view();
        }
        if (!order.acceptsIntention()) throw new CancellationConflictException();
        if (existing.isEmpty()) request(orderId,correlationId);
        var process=store.findByOrder(orderId).orElseThrow();
        var at=clock.instant().truncatedTo(ChronoUnit.MICROS);
        store.confirm(process,at,actor.userId(),correlationId);
        audit.record(new AuditCommand(actor.userId(),"ORDER_CANCELLED","ORDER",orderId.toString(),correlationId,
                Map.of("reasonCode","CUSTOMER_REQUEST","previousStatus","IN_PREPARATION",
                       "newStatus","CANCELLED","cancellationId",process.id().toString(),"occurredAt",at.toString())));
        return store.findByOrder(orderId).orElseThrow().view();
    }

    @Transactional(readOnly=true)
    public CancellationView get(UUID orderId) {
        actor("ORDER_READ_OWN");
        return store.findOwned(orderId,customer()).orElseThrow(OrderNotFoundException::new).view();
    }

    private CurrentActorView actor(String authority) {
        return actors.find().filter(a->a.hasAuthority(authority))
                .orElseThrow(()->new AccessDeniedException("Owned Order authority required"));
    }
    private UUID customer() {
        return customers.findCustomerId().orElseThrow(()->new AccessDeniedException("Customer identity required"));
    }
}
