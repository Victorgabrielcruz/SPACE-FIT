package com.spacefit.order;

import com.spacefit.order.application.*;
import com.spacefit.order.application.port.CheckoutOrderStore;
import com.spacefit.shared.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.*;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Testcontainers(disabledWithoutDocker=true)
@SpringBootTest(properties={"spring.docker.compose.enabled=false","spacefit.messaging.dispatch-interval=1h"})
@Import(OrderFulfillmentIntegrationTest.Consumers.class)
class OrderFulfillmentIntegrationTest {
    @Container @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
            .withDatabaseName("spacefit_fulfillment_test").withUsername("spacefit").withPassword("spacefit_test");
    @Autowired OrderFulfillmentService fulfillment;
    @Autowired CheckoutOrderStore checkout;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager manager;
    @MockitoBean CurrentActor actors;
    UUID actorId;
    @BeforeEach void actor() {
        actorId=UUID.randomUUID();
        jdbc.update("""
            insert into identity.app_user (id,email,password_hash,active,created_at,updated_at)
            values (?,?,'synthetic-test-hash',true,now(),now())
            """,actorId,actorId+"@example.test");
        when(actors.find()).thenReturn(Optional.of(new CurrentActorView(actorId,Set.of("ORDER_UPDATE_STATUS"))));
    }
    @Test void transitionRetryAuditImmutableAndRegistryExactlyOnce() throws Exception {
        UUID customer=UUID.randomUUID(), id=fixture(customer);
        UUID correlation=UUID.randomUUID();
        var shipped=fulfillment.ship(id,correlation);
        var delivered=fulfillment.deliver(id,UUID.randomUUID());
        assertEquals(shipped.shippedAt(),delivered.shippedAt());
        assertTrue(!delivered.deliveredAt().isBefore(shipped.shippedAt()));
        assertEquals(delivered,fulfillment.ship(id,UUID.randomUUID()));
        assertEquals(delivered,fulfillment.deliver(id,UUID.randomUUID()));
        assertEquals(2L,jdbc.queryForObject("select version from orders.checkout_order where id=?",Long.class,id));
        assertEquals(2,jdbc.queryForObject("select count(*) from identity.audit_log where resource_id=?",Integer.class,id.toString()));
        assertEquals(1,jdbc.queryForObject("""
            select count(*) from identity.audit_log where resource_id=? and user_id=?
            and correlation_id=? and action='ORDER_SHIPPED'
            and metadata->>'previousStatus'='IN_PREPARATION' and metadata->>'newStatus'='SHIPPED'
            and metadata->>'occurredAt' is not null
            """,Integer.class,id.toString(),actorId,correlation));
        assertThrows(org.springframework.dao.DataAccessException.class,() -> jdbc.update(
                "update identity.audit_log set action='ORDER_DELIVERED' where resource_id=?",id.toString()));
        assertThrows(org.springframework.dao.DataAccessException.class,() -> jdbc.update(
                "delete from identity.audit_log where resource_id=?",id.toString()));
        awaitRegistry(id,OrderShippedEvent.class); awaitRegistry(id,OrderDeliveredEvent.class);
        assertEquals(0,jdbc.queryForObject("select count(*) from messaging.outbound_message where aggregate_id=?",Integer.class,id));
        var own=checkout.findOwned(id,customer).orElseThrow();
        assertEquals(delivered.deliveredAt(),own.deliveredAt());
        assertTrue(checkout.findOwned(id,UUID.randomUUID()).isEmpty());
    }
    @Test void rollbackLeavesNoStateAuditOrPublication() {
        UUID id=fixture(UUID.randomUUID());
        var tx=new TransactionTemplate(manager);
        assertThrows(IllegalStateException.class,() -> tx.execute(s -> {
            fulfillment.ship(id,UUID.randomUUID()); throw new IllegalStateException("controlled rollback");
        }));
        assertEquals("IN_PREPARATION",status(id));
        assertEquals(0,jdbc.queryForObject("select count(*) from identity.audit_log where resource_id=?",Integer.class,id.toString()));
        assertEquals(0,jdbc.queryForObject("select count(*) from event_publication where serialized_event like ?",Integer.class,"%"+id+"%"));
    }
    @Test void simultaneousShipmentsHaveOneBusinessEffect() throws Exception {
        UUID id=fixture(UUID.randomUUID()); CountDownLatch start=new CountDownLatch(1);
        try (var pool=Executors.newFixedThreadPool(2)) {
            Callable<OrderFulfillmentView> command=() -> { start.await(); return fulfillment.ship(id,UUID.randomUUID()); };
            var first=pool.submit(command); var second=pool.submit(command); start.countDown();
            assertEquals(first.get(10,TimeUnit.SECONDS),second.get(10,TimeUnit.SECONDS));
        }
        assertEquals(1,jdbc.queryForObject("select count(*) from identity.audit_log where resource_id=?",Integer.class,id.toString()));
        awaitRegistry(id,OrderShippedEvent.class);
    }
    @Test void cancellationCommitWinsAndWaitingShipmentRejects() throws Exception {
        UUID id=fixture(UUID.randomUUID()); CountDownLatch locked=new CountDownLatch(1), release=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)) {
            var cancel=pool.submit(() -> new TransactionTemplate(manager).execute(s -> {
                jdbc.queryForObject("select id from orders.checkout_order where id=? for update",UUID.class,id);
                locked.countDown(); await(release);
                return jdbc.update("""
                    update orders.checkout_order set status='CANCELLED',cancelled_at=now(),
                    cancelled_actor_id=?,cancelled_correlation_id=?,version=version+1
                    where id=? and status='IN_PREPARATION'
                    """,actorId,UUID.randomUUID(),id);
            }));
            assertTrue(locked.await(5,TimeUnit.SECONDS));
            var ship=pool.submit(() -> fulfillment.ship(id,UUID.randomUUID()));
            assertThrows(TimeoutException.class,() -> ship.get(200,TimeUnit.MILLISECONDS));
            release.countDown(); assertEquals(1,cancel.get(10,TimeUnit.SECONDS));
            assertInstanceOf(OrderFulfillmentConflictException.class,
                    assertThrows(ExecutionException.class,() -> ship.get(10,TimeUnit.SECONDS)).getCause());
        }
        assertEquals("CANCELLED",status(id));
        assertEquals(0,jdbc.queryForObject("select count(*) from event_publication where serialized_event like ?",Integer.class,"%"+id+"%"));
    }
    @Test void shipmentCommitWinsAndWaitingCancellationCannotCommit() throws Exception {
        UUID id=fixture(UUID.randomUUID()); CountDownLatch changed=new CountDownLatch(1), release=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)) {
            var ship=pool.submit(() -> new TransactionTemplate(manager).execute(s -> {
                var view=fulfillment.ship(id,UUID.randomUUID()); changed.countDown(); await(release); return view;
            }));
            assertTrue(changed.await(5,TimeUnit.SECONDS));
            var cancel=pool.submit(() -> new TransactionTemplate(manager).execute(s -> {
                jdbc.queryForObject("select id from orders.checkout_order where id=? for update",UUID.class,id);
                return jdbc.update("""
                    update orders.checkout_order set status='CANCELLED',cancelled_at=now(),
                    cancelled_actor_id=?,cancelled_correlation_id=?,version=version+1
                    where id=? and status='IN_PREPARATION'
                    """,actorId,UUID.randomUUID(),id);
            }));
            assertThrows(TimeoutException.class,() -> cancel.get(200,TimeUnit.MILLISECONDS));
            release.countDown(); assertEquals("SHIPPED",ship.get(10,TimeUnit.SECONDS).status());
            assertEquals(0,cancel.get(10,TimeUnit.SECONDS));
        }
        assertEquals("SHIPPED",status(id)); awaitRegistry(id,OrderShippedEvent.class);
    }
    @Test void schemaRejectsDeliveryWithoutShipmentAndServiceRejectsLegacyPaid() {
        UUID id=fixture(UUID.randomUUID());
        assertThrows(org.springframework.dao.DataAccessException.class,() -> jdbc.update(
                "update orders.checkout_order set status='DELIVERED' where id=?",id));
        assertThrows(OrderFulfillmentConflictException.class,() -> fulfillment.deliver(id,UUID.randomUUID()));
        jdbc.update("""
            update orders.checkout_order set status='PAID',legacy_lifecycle=true,
            in_preparation_at=null,in_preparation_actor_id=null,in_preparation_correlation_id=null where id=?
            """,id);
        assertThrows(OrderFulfillmentConflictException.class,() -> fulfillment.ship(id,UUID.randomUUID()));
        assertEquals("PAID",status(id));
    }
    private UUID fixture(UUID customer) {
        UUID id=UUID.randomUUID();
        jdbc.update("""
            insert into orders.checkout_order
            (id,request_id,request_fingerprint,order_number,customer_id,cart_id,cart_version,
            payment_id,reservation_id,fulfillment_type,status,subtotal,delivery_fee,total,
            created_at,payment_status,payment_resolved_at,in_preparation_at,
            in_preparation_actor_id,in_preparation_correlation_id)
            values (?,?,?, ?,?,?,0,?,?,'PICKUP','IN_PREPARATION',10,0,10,now(),
            'APPROVED',now()-interval '1 minute',now()-interval '1 minute',?,?)
            """,id,UUID.randomUUID(),"0".repeat(64),
            "SF-%08d".formatted(jdbc.queryForObject("select nextval('orders.order_number_seq')",Long.class)),
            customer,UUID.randomUUID(),
            UUID.randomUUID(),UUID.randomUUID(),actorId,UUID.randomUUID());
        return id;
    }
    private String status(UUID id) { return jdbc.queryForObject("select status from orders.checkout_order where id=?",String.class,id); }
    private static void await(CountDownLatch latch) {
        try { if(!latch.await(10,TimeUnit.SECONDS)) throw new IllegalStateException("Timed out"); }
        catch(InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException(e); }
    }
    private void awaitRegistry(UUID id,Class<?> event) throws Exception {
        for(int i=0;i<100;i++) {
            if(jdbc.queryForObject("""
                select count(*) from event_publication where event_type=? and serialized_event like ? and status='COMPLETED'
                """,Integer.class,event.getName(),"%"+id+"%")==1) return;
            Thread.sleep(50);
        }
        fail("Exactly one completed Registry publication expected for "+event.getSimpleName());
    }
    /** Test-only future consumer: proves the real Registry without inventing a production capability. */
    @TestConfiguration(proxyBeanMethods=false)
    static class Consumers {
        @Bean Consumer consumer() { return new Consumer(); }
    }
    static class Consumer {
        @ApplicationModuleListener public void shipped(OrderShippedEvent event) { }
        @ApplicationModuleListener public void delivered(OrderDeliveredEvent event) { }
    }
}
