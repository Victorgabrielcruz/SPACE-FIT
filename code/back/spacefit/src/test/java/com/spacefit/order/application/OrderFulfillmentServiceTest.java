package com.spacefit.order.application;

import com.spacefit.order.*;
import com.spacefit.order.application.port.OrderFulfillmentStore;
import com.spacefit.shared.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class OrderFulfillmentServiceTest {
    final OrderFulfillmentStore store = mock(OrderFulfillmentStore.class);
    final CurrentActor actors = mock(CurrentActor.class);
    final AuditApi audit = mock(AuditApi.class);
    final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    final Instant now = Instant.parse("2026-09-30T12:00:00Z");
    final UUID id = UUID.randomUUID(), actorId = UUID.randomUUID(), correlation = UUID.randomUUID();
    final OrderFulfillmentService service = new OrderFulfillmentService(store, actors, audit,
            events, Clock.fixed(now, ZoneOffset.UTC));
    @BeforeEach void actor() {
        when(actors.find()).thenReturn(Optional.of(new CurrentActorView(actorId, Set.of("ORDER_UPDATE_STATUS"))));
    }
    @Test void deniedBeforeAnyResourceLookup() {
        when(actors.find()).thenReturn(Optional.of(new CurrentActorView(actorId, Set.of("ORDER_READ_OWN"))));
        assertThrows(AccessDeniedException.class, () -> service.ship(id, correlation));
        assertThrows(AccessDeniedException.class, () -> service.deliver(id, correlation));
        verifyNoInteractions(store, audit, events);
    }
    @Test void absentActorCannotTransition() {
        when(actors.find()).thenReturn(Optional.empty());
        assertThrows(AccessDeniedException.class, () -> service.ship(id, correlation));
        verifyNoInteractions(store);
    }
    @Test void authorizedShipmentPublishesAndAuditsAuthoritativeActor() {
        when(store.lock(id)).thenReturn(Optional.of(view("IN_PREPARATION", null, null)));
        assertEquals("SHIPPED", service.ship(id, correlation).status());
        verify(store).transition(id, OrderLifecycle.IN_PREPARATION, OrderLifecycle.SHIPPED, now, actorId, correlation);
        verify(audit).record(argThat(c -> c.actorId().equals(actorId)
                && c.correlationId().equals(correlation) && c.metadata().get("previousStatus").equals("IN_PREPARATION")
                && c.metadata().get("newStatus").equals("SHIPPED") && c.metadata().get("occurredAt").equals(now.toString())));
        verify(events).publishEvent(any(OrderShippedEvent.class));
    }
    @Test void shipmentRetryAfterDeliveryDoesNotRepublishOrRewriteHistory() {
        var existing = view("DELIVERED", now.minusSeconds(2), now.minusSeconds(1));
        when(store.lock(id)).thenReturn(Optional.of(existing));
        assertEquals(existing, service.ship(id, correlation));
        assertEquals(existing, service.deliver(id, UUID.randomUUID()));
        verifyNoInteractions(audit, events);
        verify(store, never()).transition(any(), any(), any(), any(), any(), any());
    }
    @Test void invalidAndLegacyStatesCannotBeAdvanced() {
        for (String state : List.of("PENDING_PAYMENT", "PAID", "CANCELLED")) {
            when(store.lock(id)).thenReturn(Optional.of(view(state, null, null)));
            assertThrows(OrderFulfillmentConflictException.class, () -> service.ship(id, correlation));
            assertThrows(OrderFulfillmentConflictException.class, () -> service.deliver(id, correlation));
        }
        when(store.lock(id)).thenReturn(Optional.of(view("IN_PREPARATION", null, null)));
        assertThrows(OrderFulfillmentConflictException.class, () -> service.deliver(id, correlation));
        verifyNoInteractions(audit, events);
    }
    @Test void missingOrderAndClockRegressionAreRejected() {
        when(store.lock(id)).thenReturn(Optional.empty());
        assertThrows(OrderNotFoundException.class, () -> service.ship(id, correlation));
        when(store.lock(id)).thenReturn(Optional.of(new OrderFulfillmentView(id, "IN_PREPARATION",
                now.plusSeconds(1), null, null)));
        assertThrows(OrderFulfillmentConflictException.class, () -> service.ship(id, correlation));
        verifyNoInteractions(audit, events);
    }
    private OrderFulfillmentView view(String state, Instant shipped, Instant delivered) {
        return new OrderFulfillmentView(id, state, now.minusSeconds(10), shipped, delivered);
    }
}
