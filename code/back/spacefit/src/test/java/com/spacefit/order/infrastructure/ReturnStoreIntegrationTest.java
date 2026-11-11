package com.spacefit.order.infrastructure;

import com.spacefit.order.application.ReturnConflictException;
import com.spacefit.order.application.port.ReturnStore;
import com.spacefit.order.application.port.ReturnStore.*;
import com.spacefit.order.domain.ReturnProcess;
import com.spacefit.order.domain.ReturnProcess.ItemStatus;
import com.spacefit.order.domain.ReturnProcess.Status;
import com.spacefit.order.infrastructure.ReturnOrderFixture.Fixture;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import javax.sql.DataSource;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static com.spacefit.order.application.port.ReturnStore.PhysicalFinding.*;
import static com.spacefit.order.domain.ReturnProcess.Category.COMMERCIAL;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@SpringJUnitConfig(ReturnStoreIntegrationTest.Persistence.class)
class ReturnStoreIntegrationTest {
    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
            .withDatabaseName("return_foundation").withUsername("spacefit").withPassword("spacefit_test");

    @Autowired ReturnStore store;
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSourceTransactionManager manager;

    @Test
    void requestAndReviewDoNotReserveAndReviewReplayCannotReopenAfterAuthorization() {
        var order = fixture(3);
        var request = action();
        var first = store.open(order.id(), uuid(), order.customerId(), COMMERCIAL, List.of(order.request(0, 3)), request);
        assertEquals(request.actorId(), first.requestedBy());
        var competing = open(order, order.request(0, 3));
        var review = action();
        UUID reason = uuid();
        assertEquals(Status.UNDER_REVIEW, store.review(order.id(), first.id(), reason, review).status());
        assertEquals(0, used(order, 0));
        var approved = store.authorize(order.id(), first.id(), action());
        assertEquals(Status.AWAITING_RETURN, approved.status());
        assertEquals(approved, store.review(order.id(), first.id(), reason, review));
        assertEquals(approved, store.open(order.id(), first.id(), order.customerId(), COMMERCIAL,
                List.of(order.request(0, 3)), request));
        assertEquals(approved, store.authorize(order.id(), first.id(), action()));
        assertThrows(ReturnConflictException.class, () -> store.authorize(order.id(), competing.id(), action()));
        assertEquals(3, used(order, 0));
        assertEquals(List.of("REQUESTED", "REVIEW_STARTED", "AUTHORIZED"), history(first.id()));
        assertEquals(review.actorId(), jdbc.queryForObject("""
                SELECT actor_id FROM orders.return_transition WHERE return_id = ? AND correlation_id = ? AND evidence_id = ?
                """, UUID.class, first.id(), review.correlationId(), reason));
        assertEquals(Status.UNDER_REVIEW, store.review(order.id(), first.id(), uuid(), action()).status());
        assertEquals(3, used(order, 0));
    }

    @Test
    void ownershipDeliveryMembershipAndQuantitiesAreRevalidated() {
        var order = fixture(3);
        var other = fixture(4);
        assertThrows(IllegalArgumentException.class, () -> order.request(0, 0));
        assertThrows(IllegalArgumentException.class, () -> order.request(0, -1));
        assertThrows(IllegalArgumentException.class, () -> open(order, order.request(0, 1), order.request(0, 1)));
        assertThrows(ReturnConflictException.class, () -> open(order, order.request(0, 4)));
        assertThrows(ReturnConflictException.class, () -> open(order, other.request(0, 1)));
        assertThrows(ReturnConflictException.class, () -> store.open(order.id(), uuid(), other.customerId(), COMMERCIAL,
                List.of(order.request(0, 1)), action()));
        var undelivered = fixture(false, 3);
        assertThrows(ReturnConflictException.class, () -> open(undelivered, undelivered.request(0, 1)));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM orders.return_process WHERE order_id = ?", Integer.class, order.id()));
        var valid = open(order, order.request(0, 1));
        assertThrows(ReturnConflictException.class, () -> store.open(order.id(), valid.id(), order.customerId(), COMMERCIAL,
                List.of(order.request(0, 2)), action()));
        assertTrue(store.find(other.id(), valid.id()).isEmpty());
    }

    @Test
    void concurrentAuthorizationWaitsForOrderThenRecomputesCapacity() throws Exception {
        var order = fixture(3);
        var first = open(order, order.request(0, 2));
        var second = open(order, order.request(0, 2));
        var locked = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var winner = workers.submit(() -> new TransactionTemplate(manager).execute(transaction -> {
                var result = store.authorize(order.id(), first.id(), action());
                locked.countDown();
                await(release);
                return result;
            }));
            try {
                await(locked);
                var contender = workers.submit(() -> store.authorize(order.id(), second.id(), action()));
                assertOrderLockWait();
                release.countDown();
                assertEquals(Status.AWAITING_RETURN, winner.get(10, TimeUnit.SECONDS).status());
                var failure = assertThrows(ExecutionException.class, () -> contender.get(10, TimeUnit.SECONDS));
                assertInstanceOf(ReturnConflictException.class, failure.getCause());
            } finally {
                release.countDown();
            }
        }
        assertEquals(2, used(order, 0));
        assertEquals(List.of("REQUESTED"), history(second.id()));
    }

    @Test
    void concurrentReviewRereadsAfterAuthorizationAndPreservesCommitments() throws Exception {
        var order = fixture(2);
        var request = open(order, order.request(0, 2));
        var locked = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var authorization = workers.submit(() -> new TransactionTemplate(manager).execute(transaction -> {
                var result = store.authorize(order.id(), request.id(), action());
                locked.countDown();
                await(release);
                return result;
            }));
            try {
                await(locked);
                var review = workers.submit(() -> store.review(order.id(), request.id(), uuid(), action()));
                assertOrderLockWait();
                release.countDown();
                assertEquals(Status.AWAITING_RETURN, authorization.get(10, TimeUnit.SECONDS).status());
                assertEquals(Status.UNDER_REVIEW, review.get(10, TimeUnit.SECONDS).status());
            } finally {
                release.countDown();
            }
        }
        assertEquals(2, used(order, 0));
        assertEquals(List.of("REQUESTED", "AUTHORIZED", "REVIEW_STARTED"), history(request.id()));
    }

    @Test
    void withdrawalBeforeAuthorizationAndOnLastLineIsIdempotent() {
        var order = fixture(2, 3);
        var request = open(order, order.request(0, 2), order.request(1, 3));
        var first = item(request, order, 0);
        var second = item(request, order, 1);
        var withdrawn = store.withdrawItem(order.id(), request.id(), first.id(), order.customerId(),
                Map.of(first.id(), evidence(first, ABSENCE_VERIFIED)), action());
        assertEquals(Status.REQUESTED, withdrawn.status());
        assertEquals(0, used(order, 0));
        assertEquals(ItemStatus.WITHDRAWN, item(withdrawn, order, 0).status());
        store.authorize(order.id(), request.id(), action());
        assertEquals(0, used(order, 0));
        assertEquals(3, used(order, 1));
        var proof = Map.of(first.id(), evidence(first, ABSENCE_VERIFIED), second.id(), evidence(second, ABSENCE_VERIFIED));
        var closed = store.withdrawItem(order.id(), request.id(), second.id(), order.customerId(), proof, action());
        assertEquals(Status.WITHDRAWN, closed.status());
        assertEquals(0, used(order, 1));
        assertEquals(closed, store.withdrawItem(order.id(), request.id(), second.id(), order.customerId(), proof, action()));
        assertEquals(List.of("REQUESTED", "ITEM_WITHDRAWN", "AUTHORIZED", "ITEM_WITHDRAWN", "WITHDRAWAL_VERIFIED", "WITHDRAWN"),
                history(request.id()));
    }

    @Test
    void lastLineWithdrawalCannotCloseWithKnownOrUncertainArrivalOfPreviouslyWithdrawnLine() {
        var order = fixture(2, 3);
        var request = open(order, order.request(0, 2), order.request(1, 3));
        store.authorize(order.id(), request.id(), action());
        var first = item(request, order, 0);
        var second = item(request, order, 1);
        store.withdrawItem(order.id(), request.id(), first.id(), order.customerId(),
                Map.of(first.id(), evidence(first, ABSENCE_VERIFIED)), action());
        var known = Map.of(first.id(), evidence(first, ARRIVAL_KNOWN), second.id(), evidence(second, ABSENCE_VERIFIED));
        assertThrows(ReturnConflictException.class, () -> store.withdraw(order.id(), request.id(), order.customerId(), known, action()));
        assertEquals(3, used(order, 1));
        var uncertain = Map.of(first.id(), evidence(first, LINK_UNCERTAIN), second.id(), evidence(second, ABSENCE_VERIFIED));
        assertEquals(Status.UNDER_REVIEW, store.withdrawItem(order.id(), request.id(), second.id(), order.customerId(), uncertain, action()).status());
        assertEquals(0, used(order, 1));
        assertEquals(List.of("REQUESTED", "AUTHORIZED", "ITEM_WITHDRAWN", "ITEM_WITHDRAWN", "WITHDRAWAL_REVIEW"), history(request.id()));
        assertThrows(ReturnConflictException.class, () -> store.withdraw(order.id(), request.id(), order.customerId(), known, action()));
    }

    @Test
    void wholeWithdrawalNeedsEvidenceForEveryLineAndReleasesAtomically() {
        var order = fixture(2, 3);
        var request = open(order, order.request(0, 2), order.request(1, 3));
        store.authorize(order.id(), request.id(), action());
        var first = item(request, order, 0);
        var second = item(request, order, 1);
        var firstEvidence = evidence(first, ABSENCE_VERIFIED);
        assertThrows(ReturnConflictException.class, () -> store.withdraw(order.id(), request.id(), order.customerId(),
                Map.of(first.id(), firstEvidence, second.id(), firstEvidence), action()));
        for (var finding : List.of(ARRIVAL_KNOWN, LINK_UNCERTAIN)) {
            assertThrows(ReturnConflictException.class, () -> store.withdraw(order.id(), request.id(), order.customerId(),
                    Map.of(first.id(), firstEvidence, second.id(), evidence(second, finding)), action()));
        }
        assertEquals(2, used(order, 0));
        assertEquals(3, used(order, 1));
        assertEquals(List.of("REQUESTED", "AUTHORIZED"), history(request.id()));
        var proof = Map.of(first.id(), firstEvidence, second.id(), evidence(second, ABSENCE_VERIFIED));
        var closed = store.withdraw(order.id(), request.id(), order.customerId(), proof, action());
        assertEquals(Status.WITHDRAWN, closed.status());
        assertEquals(closed, store.withdraw(order.id(), request.id(), order.customerId(), proof, action()));
        assertEquals(0, used(order, 0));
        assertEquals(0, used(order, 1));
        assertEquals(List.of("REQUESTED", "AUTHORIZED", "ITEM_WITHDRAWN", "ITEM_WITHDRAWN", "WITHDRAWN"), history(request.id()));
    }

    @Test
    void mixedProjectionKeepsReceivedConsumedAndOtherLinesIndependent() {
        var order = fixture(2, 3, 4);
        var request = open(order, order.request(0, 2), order.request(1, 3), order.request(2, 4));
        store.authorize(order.id(), request.id(), action());
        var received = item(request, order, 0);
        var waiting = item(request, order, 1);
        var withdrawn = item(request, order, 2);
        // Materialize a future receipt fact for projection testing. This sprint has no receipt command.
        jdbc.update("UPDATE orders.return_item SET status = 'RECEIVED' WHERE id = ?", received.id());
        assertThrows(ReturnConflictException.class, () -> store.withdrawItem(order.id(), request.id(), received.id(),
                order.customerId(), Map.of(received.id(), evidence(received, ABSENCE_VERIFIED)), action()));
        assertThrows(ReturnConflictException.class, () -> store.withdraw(order.id(), request.id(), order.customerId(),
                Map.of(received.id(), evidence(received, ABSENCE_VERIFIED), waiting.id(), evidence(waiting, ABSENCE_VERIFIED),
                        withdrawn.id(), evidence(withdrawn, ABSENCE_VERIFIED)), action()));
        assertThrows(ReturnConflictException.class, () -> open(order, order.request(0, 1)));
        var mixed = store.withdrawItem(order.id(), request.id(), withdrawn.id(), order.customerId(),
                Map.of(withdrawn.id(), evidence(withdrawn, ABSENCE_VERIFIED)), action());
        assertEquals(Status.AWAITING_RETURN, mixed.status());
        assertEquals(ItemStatus.RECEIVED, item(mixed, order, 0).status());
        assertEquals(ItemStatus.AWAITING_RETURN, item(mixed, order, 1).status());
        assertEquals(ItemStatus.WITHDRAWN, item(mixed, order, 2).status());
        assertEquals(2, used(order, 0));
        assertEquals(3, used(order, 1));
        assertEquals(0, used(order, 2));
    }

    @Test
    void failureAfterMultipleItemChangesRollsBackStateAndHistory() {
        var order = fixture(2, 3);
        var request = open(order, order.request(0, 2), order.request(1, 3));
        assertThrows(IllegalStateException.class, () -> new TransactionTemplate(manager).executeWithoutResult(transaction -> {
            assertEquals(Status.AWAITING_RETURN, store.authorize(order.id(), request.id(), action()).status());
            assertEquals(2, used(order, 0));
            assertEquals(3, used(order, 1));
            assertEquals(List.of("REQUESTED", "AUTHORIZED"), history(request.id()));
            throw new IllegalStateException("Injected after local writes");
        }));
        assertEquals(0, used(order, 0));
        assertEquals(0, used(order, 1));
        assertEquals(List.of("REQUESTED"), history(request.id()));
        assertEquals(request, store.find(order.id(), request.id()).orElseThrow());
    }

    @Test
    void sqlRejectsCrossOrderReferencesInvalidStateAndHistoryMutation() {
        var order = fixture(3, 2);
        var other = fixture(4);
        var request = open(order, order.request(0, 1));
        var competing = open(order, order.request(1, 1));
        assertThrows(DataIntegrityViolationException.class, () -> rawItem(request.id(), other.id(), other.items().getFirst(), 1, "REQUESTED"));
        assertThrows(DataIntegrityViolationException.class, () -> rawItem(request.id(), order.id(), other.items().getFirst(), 1, "REQUESTED"));
        assertThrows(DataIntegrityViolationException.class, () -> rawItem(request.id(), order.id(), order.items().get(1), 0, "REQUESTED"));
        assertThrows(DataIntegrityViolationException.class, () -> rawItem(request.id(), order.id(), order.items().get(1), 1, "COMPLETED"));
        assertThrows(DataIntegrityViolationException.class, () -> rawItem(request.id(), order.id(), order.items().getFirst(), 1, "REQUESTED"));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                INSERT INTO orders.return_transition(return_id, return_item_id, kind, actor_id, correlation_id, recorded_at, evidence_id)
                VALUES (?, ?, 'ITEM_WITHDRAWN', ?, ?, now(), ?)
                """, request.id(), competing.items().getFirst().id(), uuid(), uuid(), uuid()));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("DELETE FROM orders.return_transition WHERE return_id = ?", request.id()));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("UPDATE orders.return_transition SET actor_id = ? WHERE return_id = ?", uuid(), request.id()));
        assertEquals(List.of("REQUESTED"), history(request.id()));
    }

    private void rawItem(UUID returnId, UUID orderId, UUID orderItemId, long quantity, String status) {
        jdbc.update("INSERT INTO orders.return_item(id, return_id, order_id, order_item_id, quantity, status) VALUES (?, ?, ?, ?, ?, ?)",
                uuid(), returnId, orderId, orderItemId, quantity, status);
    }

    private void assertOrderLockWait() throws InterruptedException {
        for (int attempt = 0; attempt < 100; attempt++) {
            if (Boolean.TRUE.equals(jdbc.queryForObject("""
                    SELECT EXISTS (SELECT 1 FROM pg_stat_activity WHERE datname = current_database()
                                   AND wait_event_type = 'Lock' AND query LIKE '%SELECT customer_id FROM orders.checkout_order%')
                    """, Boolean.class))) return;
            Thread.sleep(25);
        }
        fail("The competing transaction did not wait for the Order row lock");
    }

    private ReturnProcess open(Fixture order, RequestedItem... items) {
        return store.open(order.id(), uuid(), order.customerId(), COMMERCIAL, List.of(items), action());
    }

    private static ReturnProcess.Item item(ReturnProcess process, Fixture order, int index) {
        return process.items().stream().filter(item -> item.orderItemId().equals(order.items().get(index))).findFirst().orElseThrow();
    }

    private long used(Fixture order, int index) {
        return jdbc.queryForObject("""
                SELECT COALESCE(SUM(quantity), 0) FROM orders.return_item
                WHERE order_id = ? AND order_item_id = ? AND status IN ('AWAITING_RETURN', 'RECEIVED')
                """, Long.class, order.id(), order.items().get(index));
    }

    private List<String> history(UUID returnId) {
        return jdbc.queryForList("SELECT kind FROM orders.return_transition WHERE return_id = ? ORDER BY id", String.class, returnId);
    }

    private static PhysicalEvidence evidence(ReturnProcess.Item item, PhysicalFinding finding) {
        return new PhysicalEvidence(uuid(), item.id(), finding);
    }

    private static Transition action() { return new Transition(uuid(), uuid()); }

    private static UUID uuid() { return UUID.randomUUID(); }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Timed out waiting for test transaction");
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(failure);
        }
    }

    private Fixture fixture(long... quantities) { return fixture(true, quantities); }

    private Fixture fixture(boolean delivered, long... quantities) {
        return ReturnOrderFixture.insert(jdbc, delivered, quantities);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableTransactionManagement
    static class Persistence {
        @Bean DataSource dataSource() {
            var source = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
            Flyway.configure().dataSource(source).locations("classpath:db/migration/order").load().migrate();
            return source;
        }
        @Bean JdbcTemplate jdbcTemplate(DataSource source) { return new JdbcTemplate(source); }
        @Bean DataSourceTransactionManager transactionManager(DataSource source) { return new DataSourceTransactionManager(source); }
        @Bean ReturnStore returnStore(JdbcTemplate jdbc) { return new JdbcReturnStore(jdbc); }
    }
}
