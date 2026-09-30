package com.spacefit.order;

import com.spacefit.cart.CartSnapshot;
import com.spacefit.cart.CartSnapshotItem;
import com.spacefit.cart.application.CartApplicationService;
import com.spacefit.catalog.CatalogItemRequest;
import com.spacefit.catalog.CatalogOrderQuote;
import com.spacefit.catalog.CatalogReservationResult;
import com.spacefit.catalog.application.CatalogModuleApi;
import com.spacefit.customer.CustomerCheckoutView;
import com.spacefit.customer.application.CustomerQueryService;
import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.infrastructure.persistence.OutboundMessageRepository;
import com.spacefit.messaging.infrastructure.transport.MessageTransport;
import com.spacefit.order.application.OrderNotFoundException;
import com.spacefit.order.application.OrderPaymentService;
import com.spacefit.order.application.OrderFulfillmentService;
import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import com.spacefit.customer.AddressSnapshot;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.modulith.events.ApplicationModuleListener;
import com.spacefit.payment.PaymentAttemptMethod;
import com.spacefit.payment.PaymentAttemptState;
import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.application.port.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.Set;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Exercises the committed checkout -> attempt -> local transport -> Payment -> Order path. */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"spring.docker.compose.enabled=false",
        "spacefit.messaging.dispatch-interval=1h", "spacefit.payment.fake.mode=ALWAYS_APPROVE"})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import(OrderPaymentEndToEndIntegrationTest.Consumers.class)
class OrderPaymentEndToEndIntegrationTest {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
            .withDatabaseName("spacefit_order_payment_e2e_test")
            .withUsername("spacefit")
            .withPassword("spacefit_test");

    @Autowired OrderCheckoutApi checkout;
    @Autowired OrderPaymentService orderPayments;
    @Autowired OrderFulfillmentService fulfillment;
    @Autowired PaymentRepository payments;
    @Autowired OutboundMessageRepository outbox;
    @Autowired MessageTransport localTransport;
    @Autowired ObjectMapper mapper;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean CustomerQueryService customers;
    @MockitoBean CartApplicationService carts;
    @MockitoBean CatalogModuleApi catalog;
    @MockitoBean CurrentActor actors;

    @Test
    void deliveryCheckoutThroughPaymentShipmentAndDeliveryIsOwnedAndIdempotent() throws Exception {
        UUID customerId = UUID.randomUUID();
        UUID cartId = UUID.randomUUID();
        UUID cartItemId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID(), addressId = UUID.randomUUID();
        jdbc.update("""
                insert into identity.app_user (id, email, password_hash, active, failed_login_attempts, created_at, updated_at, version)
                values (?, ?, 'synthetic-test', true, 0, now(), now(), 0)
                """, actorId, actorId + "@example.invalid");
        when(actors.find()).thenReturn(Optional.of(new CurrentActorView(actorId, Set.of("ORDER_UPDATE_STATUS"))));
        CheckoutCommand command = new CheckoutCommand(UUID.randomUUID(), customerId, 1,
                List.of(cartItemId), FulfillmentType.DELIVERY, addressId, actorId, UUID.randomUUID(), true, DeliveryPolicy.VERSION);
        when(customers.getAddressForCheckout(customerId, addressId)).thenReturn(new AddressSnapshot(addressId,
                "Synthetic customer", "00000000", "Synthetic street", "1", null, "Test", "Test", "MG", "BR"));
        when(customers.getForCheckout(customerId))
                .thenReturn(new CustomerCheckoutView(customerId, "Customer", null));
        when(carts.getCheckoutSnapshot(eq(customerId), eq(command.cartItemIds())))
                .thenReturn(new CartSnapshot(cartId, 1, customerId,
                        List.of(new CartSnapshotItem(cartItemId, variantId, 1))));
        when(catalog.quoteForOrder(any())).thenReturn(List.of(new CatalogOrderQuote(
                UUID.randomUUID(), variantId, "Product", "SKU-E2E", new BigDecimal("20.00"),
                new BigDecimal("8.00"), 1, 4, true)));
        when(catalog.reserve(eq("ORDER"), any(UUID.class), any(), eq(command.actorId()),
                eq(command.correlationId()))).thenAnswer(invocation -> new CatalogReservationResult(
                        reservationId, "ORDER", invocation.getArgument(1), "RESERVED",
                        Instant.now(), null, null, List.of(new CatalogItemRequest(variantId, 1))));

        CheckoutOrderView order = checkout.checkout(command);
        assertEquals("PENDING_PAYMENT", order.status());
        assertEquals(new BigDecimal("20.00"), order.total());
        assertThrows(OrderNotFoundException.class,
                () -> orderPayments.get(order.orderId(), UUID.randomUUID()));
        when(catalog.consumeReservation(eq("ORDER"), eq(order.orderId()), any(), any()))
                .thenReturn(new CatalogReservationResult(reservationId, "ORDER", order.orderId(),
                        "CONSUMED", Instant.now(), Instant.now(), null, List.of()));

        UUID requestId = UUID.randomUUID();
        var accepted = orderPayments.queue(order.orderId(), customerId, requestId,
                PaymentAttemptMethod.FAKE, null, command.correlationId());
        var replay = orderPayments.queue(order.orderId(), customerId, requestId,
                PaymentAttemptMethod.FAKE, null, UUID.randomUUID());
        assertEquals(accepted.attemptId(), replay.attemptId());
        assertEquals(PaymentAttemptState.QUEUED, accepted.status());
        assertEquals(PaymentProviderType.FAKE, payments.findById(order.paymentId()).orElseThrow().provider());
        EventEnvelope envelope = outbox.findAll().stream().map(message -> message.envelope(mapper))
                .filter(message -> message.aggregateId().equals(accepted.attemptId()))
                .findFirst().orElseThrow();

        localTransport.send(envelope);
        awaitOrderStatus(order.orderId(), "IN_PREPARATION");
        assertEquals("IN_PREPARATION", orderPayments.get(order.orderId(), customerId).order().status());
        assertEquals(PaymentStatus.APPROVED, payments.findById(order.paymentId()).orElseThrow().status());
        assertEquals(PaymentAttemptState.APPROVED,
                orderPayments.get(order.orderId(), customerId).attempt().status());
        localTransport.send(envelope);
        assertEquals("IN_PREPARATION", orderStatus(order.orderId()));
        verify(catalog, times(1)).consumeReservation(eq("ORDER"), eq(order.orderId()), any(), any());
        assertEquals(1, jdbc.queryForObject("select count(*) from payment.payment_attempt where payment_id = ?",
                Integer.class, order.paymentId()));
        assertEquals(command.correlationId(), envelope.correlationId());
        var preparing = orderPayments.get(order.orderId(), customerId).order();
        assertNotNull(preparing.inPreparationAt());
        assertEquals(order.deliveryAcceptance(), preparing.deliveryAcceptance());
        fulfillment.ship(order.orderId(), command.correlationId());
        var shipped = orderPayments.get(order.orderId(), customerId).order();
        assertEquals("SHIPPED", shipped.status());
        assertNotNull(shipped.shippedAt());
        assertNull(shipped.deliveredAt());
        fulfillment.deliver(order.orderId(), command.correlationId());
        var delivered = orderPayments.get(order.orderId(), customerId).order();
        assertEquals("DELIVERED", delivered.status());
        assertNotNull(delivered.deliveredAt());
        assertFalse(delivered.deliveredAt().isBefore(delivered.shippedAt()));
        assertEquals(order.total(), delivered.total());
        assertEquals(order.deliveryAcceptance(), delivered.deliveryAcceptance());
        assertThrows(OrderNotFoundException.class, () -> orderPayments.get(order.orderId(), UUID.randomUUID()));
        fulfillment.ship(order.orderId(), UUID.randomUUID());
        fulfillment.deliver(order.orderId(), UUID.randomUUID());
        localTransport.send(envelope);
        assertEquals(delivered, orderPayments.get(order.orderId(), customerId).order());
        for (Class<?> eventType : List.of(OrderShippedEvent.class, OrderDeliveredEvent.class)) {
            String serialized = awaitPublication(order.orderId(), eventType);
            var json = mapper.readTree(serialized);
            assertEquals(order.orderId().toString(), json.get("orderId").asString());
            assertEquals(actorId.toString(), json.get("actorId").asString());
            assertEquals(command.correlationId().toString(), json.get("correlationId").asString());
            assertNotNull(json.get("eventId"));
            assertNotNull(json.get("occurredAt"));
        }
        assertEquals(3, jdbc.queryForObject("select count(*) from identity.audit_log where resource_id=?",
                Integer.class, order.orderId().toString()));
        verify(catalog, times(1)).consumeReservation(eq("ORDER"), eq(order.orderId()), any(), any());
    }

    private String awaitPublication(UUID orderId, Class<?> type) throws Exception {
        for (int i = 0; i < 100; i++) {
            var rows = jdbc.queryForList("""
                    select serialized_event from event_publication where event_type=? and serialized_event like ? and status='COMPLETED'
                    """, String.class, type.getName(), "%" + orderId + "%");
            if (rows.size() == 1) return rows.getFirst();
            Thread.sleep(50);
        }
        throw new AssertionError("Expected one completed publication: " + type.getSimpleName());
    }

    @TestConfiguration(proxyBeanMethods=false)
    static class Consumers {
        @Bean Consumer consumer() { return new Consumer(); }
    }
    /** Test-only durable consumer. No production capability is invented. */
    static class Consumer {
        @ApplicationModuleListener public void shipped(OrderShippedEvent event) { }
        @ApplicationModuleListener public void delivered(OrderDeliveredEvent event) { }
    }

    private void awaitOrderStatus(UUID orderId, String expected) throws InterruptedException {
        for (int i = 0; i < 100; i++) {
            if (expected.equals(orderStatus(orderId))) return;
            Thread.sleep(50);
        }
        fail("Order did not reach " + expected + "; current status=" + orderStatus(orderId));
    }

    private String orderStatus(UUID orderId) {
        return jdbc.queryForObject("select status from orders.checkout_order where id = ?",
                String.class, orderId);
    }
}
