package com.spacefit.order;

import com.spacefit.order.application.*;
import com.spacefit.shared.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@SpringBootTest(properties={"spring.docker.compose.enabled=false","spacefit.messaging.dispatch-interval=1h"})
class CancellationIntegrationTest {
    @Container @ServiceConnection
    static final PostgreSQLContainer POSTGRES=new PostgreSQLContainer("postgres:18-alpine")
            .withDatabaseName("spacefit_cancellation_test").withUsername("spacefit").withPassword("spacefit_test");
    @Autowired CancellationService service;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager manager;
    @Autowired WebApplicationContext context;
    @MockitoBean CurrentActor actors;
    @MockitoBean CurrentCustomer customers;
    UUID actor,customer; MockMvc mvc;
    @BeforeEach void setup() {
        actor=UUID.randomUUID();customer=UUID.randomUUID();
        jdbc.update("""
                insert into identity.app_user(id,email,password_hash,active,created_at,updated_at)
                values (?,?,'synthetic-test-hash',true,now(),now())
                """,actor,actor+"@example.test");
        when(actors.find()).thenReturn(Optional.of(new CurrentActorView(actor,Set.of("ORDER_CANCEL_OWN","ORDER_READ_OWN"))));
        when(customers.findCustomerId()).thenReturn(Optional.of(customer));
        mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }
    @Test void apiPersistsOnlyIntentionWithServerIdentityAndNoBusinessEffects() throws Exception {
        UUID id=fixture();
        int outbound=count("select count(*) from messaging.outbound_message");
        mvc.perform(post(path(id)).with(user("customer").authorities(new SimpleGrantedAuthority("ORDER_CANCEL_OWN")))
                .with(csrf()).contentType("application/json").content("{}"))
                .andExpect(status().isAccepted()).andExpect(header().string("Cache-Control","no-store"))
                .andExpect(jsonPath("$.localDecisionConfirmed").value(false)).andExpect(jsonPath("$.completed").value(false));
        var view=service.get(id);
        assertFalse(view.refundSatisfied());assertFalse(view.stockSatisfied());assertFalse(view.notificationIntentionRecorded());
        assertEquals("IN_PREPARATION",jdbc.queryForObject("select status from orders.checkout_order where id=?",String.class,id));
        assertEquals("APPROVED",jdbc.queryForObject("select payment_status from orders.checkout_order where id=?",String.class,id));
        assertEquals(actor,jdbc.queryForObject("select requested_by from orders.cancellation_process where order_id=?",UUID.class,id));
        assertEquals(1,count("select count(*) from identity.audit_log where action='CANCELLATION_REQUESTED' and resource_id=?",view.cancellationId().toString()));
        assertEquals(outbound,count("select count(*) from messaging.outbound_message"));
        mvc.perform(get(path(id)).with(user("customer").authorities(new SimpleGrantedAuthority("ORDER_READ_OWN"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.cancellationId").value(view.cancellationId().toString()))
                .andExpect(jsonPath("$.requestedBy").doesNotExist()).andExpect(jsonPath("$.correlationId").doesNotExist());
    }
    @Test void concurrentRequestsReturnOneStableIdentityAndAudit() throws Exception {
        UUID id=fixture();CountDownLatch start=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)) {
            Callable<CancellationView> request=()->{await(start);return service.request(id,UUID.randomUUID());};
            var first=pool.submit(request);var second=pool.submit(request);start.countDown();
            assertEquals(first.get(15,TimeUnit.SECONDS),second.get(15,TimeUnit.SECONDS));
        }
        assertEquals(1,count("select count(*) from orders.cancellation_process where order_id=?",id));
        assertEquals(1,count("select count(*) from identity.audit_log where action='CANCELLATION_REQUESTED' and metadata->>'orderId'=?",id.toString()));
    }
    @Test void rollbackRemovesIntentionAndAuditTogether() {
        UUID id=fixture();
        assertThrows(IllegalStateException.class,()->new TransactionTemplate(manager).execute(s->{
            service.request(id,UUID.randomUUID());throw new IllegalStateException("synthetic rollback");
        }));
        assertEquals(0,count("select count(*) from orders.cancellation_process where order_id=?",id));
        assertEquals(0,count("select count(*) from identity.audit_log where metadata->>'orderId'=?",id.toString()));
    }
    @Test void anotherCustomerGetsSame404ForExistingAndMissingProcesses() throws Exception {
        UUID id=fixture();service.request(id,UUID.randomUUID());
        when(customers.findCustomerId()).thenReturn(Optional.of(UUID.randomUUID()));
        for(UUID candidate:List.of(id,UUID.randomUUID())) {
            mvc.perform(post(path(candidate)).with(csrf()).with(user("other").authorities(new SimpleGrantedAuthority("ORDER_CANCEL_OWN"))))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("ORDER_NOT_FOUND"));
            mvc.perform(get(path(candidate)).with(user("other").authorities(new SimpleGrantedAuthority("ORDER_READ_OWN"))))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("ORDER_NOT_FOUND"));
        }
        assertEquals(1,count("select count(*) from orders.cancellation_process where order_id=?",id));
    }
    @Test void permissionCsrfAndPayloadRemainFailClosed() throws Exception {
        UUID id=fixture();
        mvc.perform(get(path(id))).andExpect(status().isUnauthorized());
        mvc.perform(post(path(id)).with(csrf()).with(user("roleOnly").roles("OWNER"))).andExpect(status().isForbidden());
        mvc.perform(post(path(id)).with(user("customer").authorities(new SimpleGrantedAuthority("ORDER_CANCEL_OWN"))))
                .andExpect(status().isForbidden());
        for(String body:List.of("{\"actorId\":\"attacker\"}","{\"amount\":0}","{\"completed\":true}","[]")) {
            mvc.perform(post(path(id)).with(csrf()).with(user("customer").authorities(new SimpleGrantedAuthority("ORDER_CANCEL_OWN")))
                    .contentType("application/json").content(body)).andExpect(status().isBadRequest());
        }
        assertEquals(0,count("select count(*) from orders.cancellation_process where order_id=?",id));
        when(actors.find()).thenReturn(Optional.of(new CurrentActorView(actor,Set.of("ORDER_CANCEL"))));
        assertThrows(org.springframework.security.access.AccessDeniedException.class,()->service.request(id,UUID.randomUUID()));
    }
    @Test void schemaPreservesCanonicalIdentityAndImmutableHistory() {
        UUID id=fixture();var view=service.request(id,UUID.randomUUID());
        assertThrows(DataAccessException.class,()->jdbc.update("""
                insert into orders.cancellation_process values(?,?,?,now(),?)
                """,UUID.randomUUID(),id,actor,UUID.randomUUID()));
        assertThrows(DataAccessException.class,()->jdbc.update("update orders.cancellation_process set requested_by=? where id=?",UUID.randomUUID(),view.cancellationId()));
        assertThrows(DataAccessException.class,()->jdbc.update("delete from orders.cancellation_process where id=?",view.cancellationId()));
        assertThrows(DataAccessException.class,()->jdbc.update("""
                insert into orders.cancellation_process values(?,?,?,now(),?)
                """,UUID.randomUUID(),UUID.randomUUID(),actor,UUID.randomUUID()));
    }
    @Test void newIntentionRejectsShippedAndLegacyPaidWithoutCreatingProcess() {
        UUID id=fixture();ship(id);
        assertThrows(CancellationConflictException.class,()->service.request(id,UUID.randomUUID()));
        UUID legacy=fixture();jdbc.update("""
                update orders.checkout_order set status='PAID',legacy_lifecycle=true,
                in_preparation_at=null,in_preparation_actor_id=null,in_preparation_correlation_id=null where id=?
                """,legacy);
        assertThrows(CancellationConflictException.class,()->service.request(legacy,UUID.randomUUID()));
        assertEquals(0,count("select count(*) from orders.cancellation_process where order_id in (?,?)",id,legacy));
    }
    @Test void duplicateAfterShipmentReturnsOriginalUnconfirmedIntention() {
        UUID id=fixture();var first=service.request(id,UUID.randomUUID());ship(id);
        assertEquals(first,service.request(id,UUID.randomUUID()));assertFalse(service.get(id).localDecisionConfirmed());
    }
    @Test void waitingRequestRevalidatesStateAfterOrderLock() throws Exception {
        UUID id=fixture();CountDownLatch changed=new CountDownLatch(1),release=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)) {
            var shipment=pool.submit(()->new TransactionTemplate(manager).execute(s->{ship(id);changed.countDown();await(release);return true;}));
            assertTrue(changed.await(10,TimeUnit.SECONDS));
            var request=pool.submit(()->service.request(id,UUID.randomUUID()));
            assertThrows(TimeoutException.class,()->request.get(200,TimeUnit.MILLISECONDS));
            release.countDown();shipment.get(10,TimeUnit.SECONDS);
            assertInstanceOf(CancellationConflictException.class,assertThrows(ExecutionException.class,()->request.get(10,TimeUnit.SECONDS)).getCause());
        }
        assertEquals(0,count("select count(*) from orders.cancellation_process where order_id=?",id));
    }
    private UUID fixture() {
        UUID id=UUID.randomUUID();jdbc.update("""
                insert into orders.checkout_order(id,request_id,request_fingerprint,order_number,customer_id,
                cart_id,cart_version,payment_id,reservation_id,fulfillment_type,status,subtotal,delivery_fee,total,
                created_at,payment_status,payment_resolved_at,in_preparation_at,in_preparation_actor_id,in_preparation_correlation_id)
                values(?,?,?,?,?,?,0,?,?,'PICKUP','IN_PREPARATION',10,0,10,now(),'APPROVED',now()-interval '1 minute',
                now()-interval '1 minute',?,?)
                """,id,UUID.randomUUID(),"0".repeat(64),"C-"+id.toString().substring(0,16),customer,UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),actor,UUID.randomUUID());
        return id;
    }
    private void ship(UUID id) {jdbc.update("""
            update orders.checkout_order set status='SHIPPED',shipped_at=now(),shipped_actor_id=?,shipped_correlation_id=? where id=?
            """,actor,UUID.randomUUID(),id);}
    private int count(String sql,Object... values){return jdbc.queryForObject(sql,Integer.class,values);}
    private static String path(UUID id){return "/api/v1/orders/"+id+"/cancellation";}
    private static void await(CountDownLatch latch){try{if(!latch.await(15,TimeUnit.SECONDS))throw new IllegalStateException("Timeout");}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException(e);}}
}
