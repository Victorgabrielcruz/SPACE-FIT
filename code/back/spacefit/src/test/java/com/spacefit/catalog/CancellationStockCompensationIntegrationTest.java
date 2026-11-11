package com.spacefit.catalog;

import com.spacefit.order.application.CancellationService;
import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.shared.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Testcontainers
@SpringBootTest(properties={"spring.docker.compose.enabled=false","spacefit.messaging.dispatch-interval=1h"})
class CancellationStockCompensationIntegrationTest {
    @Container @ServiceConnection
    static final PostgreSQLContainer POSTGRES=new PostgreSQLContainer("postgres:18-alpine")
            .withDatabaseName("spacefit_compensation_test").withUsername("spacefit").withPassword("spacefit_test");
    @Autowired CatalogCancellationCompensationApi compensation;
    @Autowired CatalogInventoryApi inventory;
    @Autowired CancellationStockAuthority authority;
    @Autowired CancellationService cancellations;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager manager;
    @MockitoBean CurrentActor actors;
    @MockitoBean CurrentCustomer customers;
    UUID actor,customer;
    @BeforeEach void setup() {
        actor=UUID.randomUUID();customer=UUID.randomUUID();
        jdbc.update("""
                insert into identity.app_user(id,email,password_hash,active,created_at,updated_at)
                values (?,?,'synthetic-test-hash',true,now(),now())
                """,actor,actor+"@example.test");
        when(actors.find()).thenReturn(Optional.of(new CurrentActorView(actor,Set.of("ORDER_CANCEL_OWN","ORDER_READ_OWN"))));
        when(customers.findCustomerId()).thenReturn(Optional.of(customer));
    }
    @Test void confirmedCauseDerivesExactOriginalSalesAndStableLedgerResult() {
        var f=fixture(true);assertEquals(List.of(8L,7L),quantities(f.variants()));
        var result=compensation.compensateCancellation(f.order(),f.cancellation());
        assertEquals(2,result.size());assertEquals(List.of(10L,10L),quantities(f.variants()));
        for(var movement:result) {
            assertEquals("ONLINE_SALE_REVERSAL",movement.type());
            assertEquals("CANCELLATION",movement.referenceType());assertEquals(f.cancellation(),movement.referenceId());
            assertEquals(0,movement.newReservedQuantity());
            var row=jdbc.queryForMap("select * from catalog.stock_movement where id=?",movement.movementId());
            UUID original=(UUID)row.get("original_movement_id");
            assertEquals(actor,row.get("created_by"));
            assertEquals("ONLINE_SALE",jdbc.queryForObject("select type from catalog.stock_movement where id=?",String.class,original));
            assertEquals(f.order(),jdbc.queryForObject("select reference_id from catalog.stock_movement where id=?",UUID.class,original));
        }
        assertEquals(result,compensation.compensateCancellation(f.order(),f.cancellation()));
        assertEquals(2,reversals(f.cancellation()));
        assertEquals("CONSUMED",jdbc.queryForObject("select status from catalog.stock_reservation where id=?",String.class,f.reservation()));
        assertFalse(cancellations.get(f.order()).stockSatisfied());
    }
    @Test void concurrentDuplicateCommandsReturnSameResultWithoutDoubleIncrease() throws Exception {
        var f=fixture(true);CountDownLatch start=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)) {
            Callable<List<CatalogInventoryMovement>> command=()->{await(start);return compensation.compensateCancellation(f.order(),f.cancellation());};
            var a=pool.submit(command);var b=pool.submit(command);start.countDown();
            assertEquals(a.get(15,TimeUnit.SECONDS),b.get(15,TimeUnit.SECONDS));
        }
        assertEquals(List.of(10L,10L),quantities(f.variants()));assertEquals(2,reversals(f.cancellation()));
    }
    @Test void twoOrdersSharingMultipleSkusCompensateWithoutDeadlockOrLostUpdate() throws Exception {
        var variants=List.of(variant(),variant());var first=fixture(variants,true);var second=fixture(variants,true);
        assertEquals(List.of(6L,4L),quantities(variants));CountDownLatch start=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)) {
            var a=pool.submit(()->{await(start);return compensation.compensateCancellation(first.order(),first.cancellation());});
            var b=pool.submit(()->{await(start);return compensation.compensateCancellation(second.order(),second.cancellation());});
            start.countDown();assertEquals(2,a.get(15,TimeUnit.SECONDS).size());assertEquals(2,b.get(15,TimeUnit.SECONDS).size());
        }
        assertEquals(List.of(10L,10L),quantities(variants));
    }
    @Test void compensationAndConcurrentReservationPreservePhysicalAndReservedBalances() throws Exception {
        var f=fixture(true);CountDownLatch start=new CountDownLatch(1);UUID other=UUID.randomUUID();
        try(var pool=Executors.newFixedThreadPool(2)) {
            var reverse=pool.submit(()->{await(start);return compensation.compensateCancellation(f.order(),f.cancellation());});
            var reserve=pool.submit(()->{await(start);return inventory.reserve("ORDER",other,List.of(new CatalogItemRequest(f.variants().getFirst(),1)),actor,UUID.randomUUID());});
            start.countDown();reverse.get(15,TimeUnit.SECONDS);reserve.get(15,TimeUnit.SECONDS);
        }
        assertEquals(List.of(10L,10L),quantities(f.variants()));
        assertEquals(1L,jdbc.queryForObject("select reserved_quantity from catalog.stock where product_variant_id=?",Long.class,f.variants().getFirst()));
    }
    @Test void causeMustBeConfirmedMatchOrderAndHaveConsumedCanonicalReservation() {
        var intention=fixture(false);
        assertThrows(DomainValidationException.class,()->compensation.compensateCancellation(intention.order(),intention.cancellation()));
        var valid=fixture(true);
        for(UUID id:List.of(UUID.randomUUID(),intention.cancellation()))
            assertThrows(DomainValidationException.class,()->compensation.compensateCancellation(valid.order(),id));
        assertThrows(DomainValidationException.class,()->compensation.compensateCancellation(UUID.randomUUID(),valid.cancellation()));
        assertThrows(DomainValidationException.class,()->compensation.compensateCancellation(null,valid.cancellation()));
        jdbc.update("update orders.checkout_order set reservation_id=? where id=?",UUID.randomUUID(),valid.order());
        assertThrows(DomainValidationException.class,()->compensation.compensateCancellation(valid.order(),valid.cancellation()));
        assertEquals(0,reversals(valid.cancellation()));
    }
    @Test void orderQuantitiesCannotOverrideReservationAndOriginalSale() {
        var f=fixture(true);
        jdbc.update("update orders.checkout_order_item set quantity=99,line_total=990 where order_id=? and product_variant_id=?",f.order(),f.variants().getFirst());
        assertThrows(DomainValidationException.class,()->compensation.compensateCancellation(f.order(),f.cancellation()));
        assertEquals(List.of(8L,7L),quantities(f.variants()));assertEquals(0,reversals(f.cancellation()));
    }
    @Test void cancelledStatusWithoutConfirmedDecisionCannotAuthorizeReversal() {
        var f=fixture(false);
        jdbc.update("""
                update orders.checkout_order set status='CANCELLED',cancelled_at=now(),cancelled_actor_id=?,cancelled_correlation_id=? where id=?
                """,actor,UUID.randomUUID(),f.order());
        assertThrows(DomainValidationException.class,()->compensation.compensateCancellation(f.order(),f.cancellation()));
        assertEquals(0,reversals(f.cancellation()));
    }
    @Test void authorityRequiresCallerTransactionAndKeepsOrderLockedUntilOuterCommit() throws Exception {
        var f=fixture(true);
        assertThrows(org.springframework.transaction.IllegalTransactionStateException.class,()->authority.lockConfirmed(f.order(),f.cancellation()));
        CountDownLatch locked=new CountDownLatch(1),release=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)) {
            var holder=pool.submit(()->new TransactionTemplate(manager).execute(s->{
                assertTrue(authority.lockConfirmed(f.order(),f.cancellation()).isPresent());locked.countDown();await(release);return true;}));
            assertTrue(locked.await(10,TimeUnit.SECONDS));
            var waiter=pool.submit(()->compensation.compensateCancellation(f.order(),f.cancellation()));
            try {assertThrows(TimeoutException.class,()->waiter.get(200,TimeUnit.MILLISECONDS));}
            finally {release.countDown();}
            holder.get(15,TimeUnit.SECONDS);assertEquals(2,waiter.get(15,TimeUnit.SECONDS).size());
        }
    }
    @Test void faultAfterPartialLedgerInsertRollsBackAllStockAndLedgerThenRetrySucceeds() {
        var f=fixture(true);
        jdbc.execute("""
                create function catalog.synthetic_reversal_failure() returns trigger language plpgsql as $$
                begin if new.type='ONLINE_SALE_REVERSAL' and exists(select 1 from catalog.stock_movement
                where reference_type='CANCELLATION' and reference_id=new.reference_id) then
                raise exception 'synthetic failure after partial reversal'; end if; return new; end; $$
                """);
        jdbc.execute("create trigger tr_synthetic_reversal_failure before insert on catalog.stock_movement for each row execute function catalog.synthetic_reversal_failure()");
        try {assertThrows(DataAccessException.class,()->compensation.compensateCancellation(f.order(),f.cancellation()));}
        finally {
            jdbc.execute("drop trigger tr_synthetic_reversal_failure on catalog.stock_movement");
            jdbc.execute("drop function catalog.synthetic_reversal_failure()");
        }
        assertEquals(List.of(8L,7L),quantities(f.variants()));assertEquals(0,reversals(f.cancellation()));
        assertEquals(2,compensation.compensateCancellation(f.order(),f.cancellation()).size());
        assertEquals(List.of(10L,10L),quantities(f.variants()));
    }
    @Test void outerRollbackDoesNotLeaveCompletedStockEffect() {
        var f=fixture(true);
        assertThrows(IllegalStateException.class,()->new TransactionTemplate(manager).execute(s->{
            compensation.compensateCancellation(f.order(),f.cancellation());throw new IllegalStateException("synthetic outer rollback");}));
        assertEquals(List.of(8L,7L),quantities(f.variants()));assertEquals(0,reversals(f.cancellation()));
    }
    private Fixture fixture(boolean confirm) {return fixture(List.of(variant(),variant()),confirm);}
    private Fixture fixture(List<UUID> variants,boolean confirm) {
        UUID order=UUID.randomUUID();var items=List.of(new CatalogItemRequest(variants.get(0),2),new CatalogItemRequest(variants.get(1),3));
        var reserved=inventory.reserve("ORDER",order,items,actor,UUID.randomUUID());
        jdbc.update("""
                insert into orders.checkout_order(id,request_id,request_fingerprint,order_number,customer_id,
                cart_id,cart_version,payment_id,reservation_id,fulfillment_type,status,subtotal,delivery_fee,total,
                created_at,payment_status,payment_resolved_at,in_preparation_at,in_preparation_actor_id,in_preparation_correlation_id)
                values(?,?,?,?,?,?,0,?,?,'PICKUP','IN_PREPARATION',50,0,50,now(),'APPROVED',now()-interval '1 minute',
                now()-interval '1 minute',?,?)
                """,order,UUID.randomUUID(),"0".repeat(64),"S-"+order.toString().substring(0,16),customer,UUID.randomUUID(),UUID.randomUUID(),reserved.reservationId(),actor,UUID.randomUUID());
        for(var item:items) jdbc.update("""
                insert into orders.checkout_order_item(order_id,cart_item_id,product_variant_id,product_id,product_name,sku,quantity,unit_price,unit_cost,line_total)
                values(?,?,?,?,?,?,?,10,5,?)
                """,order,UUID.randomUUID(),item.productVariantId(),jdbc.queryForObject("select product_id from catalog.product_variant where id=?",UUID.class,item.productVariantId()),
                "synthetic product","SKU-"+item.productVariantId(),item.quantity(),item.quantity()*10);
        inventory.consumeReservation("ORDER",order,actor,UUID.randomUUID());
        var cancellation=confirm?cancellations.confirm(order,UUID.randomUUID()):cancellations.request(order,UUID.randomUUID());
        return new Fixture(order,cancellation.cancellationId(),reserved.reservationId(),variants);
    }
    private UUID variant() {
        UUID category=UUID.randomUUID(),product=UUID.randomUUID(),variant=UUID.randomUUID();
        jdbc.update("insert into catalog.category(id,name,normalized_name,active,created_at,updated_at) values (?,?,?,true,now(),now())",category,"C-"+category,"c-"+category);
        jdbc.update("insert into catalog.product(id,category_id,name,price,active,featured,created_at,updated_at) values (?,?,'synthetic',10,true,false,now(),now())",product,category);
        jdbc.update("insert into catalog.product_variant(id,product_id,sku,color,size,cost,active) values (?,?,?,'BLACK','M',5,true)",variant,product,"S-"+variant.toString().toUpperCase(Locale.ROOT));
        jdbc.update("insert into catalog.stock(id,product_variant_id,quantity,reserved_quantity,minimum_stock,updated_at,version) values (?,?,10,0,0,now(),0)",UUID.randomUUID(),variant);
        return variant;
    }
    private List<Long> quantities(List<UUID> variants) {return variants.stream().map(v->jdbc.queryForObject("select quantity from catalog.stock where product_variant_id=?",Long.class,v)).toList();}
    private int reversals(UUID cause) {return jdbc.queryForObject("select count(*) from catalog.stock_movement where type='ONLINE_SALE_REVERSAL' and reference_id=?",Integer.class,cause);}
    private static void await(CountDownLatch latch) {try{if(!latch.await(15,TimeUnit.SECONDS))throw new IllegalStateException("Timeout");}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException(e);}}
    private record Fixture(UUID order,UUID cancellation,UUID reservation,List<UUID> variants) {}
}
