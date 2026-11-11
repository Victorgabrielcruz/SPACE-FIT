package com.spacefit.order.infrastructure;

import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.infrastructure.security.IdentityPrincipal;
import com.spacefit.order.application.*;
import com.spacefit.order.application.port.*;
import com.spacefit.order.domain.ReturnOperation;
import com.spacefit.order.domain.ReturnOperation.*;
import com.spacefit.order.domain.ReturnProcess;
import com.spacefit.order.domain.ReturnProcess.ItemStatus;
import com.spacefit.shared.AuditApi;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@SpringBootTest(properties = {"spring.docker.compose.enabled=false", "spacefit.messaging.dispatch-interval=1h"})
class ReturnAdministrationIntegrationTest {
    @Container @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
            .withDatabaseName("return_administration").withUsername("spacefit").withPassword("spacefit_test");
    @Autowired ReturnStore returns;
    @Autowired ReturnAdministrationStore operations;
    @Autowired ReturnAdministrationService service;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserRepository users;
    @Autowired ObjectMapper mapper;
    @Autowired PlatformTransactionManager manager;
    @Autowired WebApplicationContext context;
    @MockitoSpyBean AuditApi audit;
    Authentication owner;
    MockMvc mvc;

    @BeforeEach void setup() {
        owner = persistedAuthentication("OWNER");
        SecurityContextHolder.getContext().setAuthentication(owner);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @AfterEach void clearContext() { SecurityContextHolder.clearContext(); }

    @Test void factualReasonIsPersistedReadableAndProtectedByReplayAndDatabaseConstraints() throws Exception {
        var sample = sample(2);
        var original = command(sample, null, Action.REVIEW, null, null);
        var missing = body(original); missing.remove("reason");
        mvc.perform(post(path(sample) + "/review").with(authentication(owner)).with(csrf())
                .contentType("application/json").content(mapper.writeValueAsBytes(missing))).andExpect(status().isBadRequest());
        SecurityContextHolder.getContext().setAuthentication(owner);
        String reason = "Packaging evidence requires operational review";
        var review = new Command(original.id(), original.orderId(), original.returnId(), null, Action.REVIEW,
                original.expectedRevision(), original.evidenceId(), null, null, null, reason);
        var recorded = service.execute(review, UUID.randomUUID());
        assertEquals(reason, jdbc.queryForObject("SELECT reason FROM orders.return_admin_operation WHERE id=?", String.class, review.id()));
        assertEquals(recorded, service.execute(review, UUID.randomUUID()));
        var changed = new Command(review.id(), review.orderId(), review.returnId(), null, Action.REVIEW,
                review.expectedRevision(), review.evidenceId(), null, null, null, "A different finding");
        assertThrows(ReturnConflictException.class, () -> service.execute(changed, UUID.randomUUID()));
        assertEquals(0, count("SELECT COUNT(*) FROM identity.audit_log WHERE resource_id=? AND metadata::text LIKE ?", review.id().toString(), "%" + reason + "%"));
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () -> jdbc.update("""
                INSERT INTO orders.return_admin_operation(id,order_id,return_id,action,evidence_id,actor_id,correlation_id,transition_after,command,reason)
                SELECT ?,order_id,return_id,action,evidence_id,actor_id,correlation_id,transition_after,command,NULL
                FROM orders.return_admin_operation WHERE id=?
                """, UUID.randomUUID(), review.id()));
        mvc.perform(get("/api/v1/admin/orders/" + sample.order().id() + "/return-operations").with(authentication(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].command.reason").value(reason));
    }

    @Test void ownerApiSeparatesFactsPreservesAuditAndLeavesAllDownstreamTablesUntouched() throws Exception {
        var sample = sample(2, 3);
        var before = downstream();
        var orderBefore = jdbc.queryForMap("SELECT * FROM orders.checkout_order WHERE id = ?", sample.order().id());
        var review = command(sample, null, Action.REVIEW, null, null);
        postOperation(sample, "review", review).andExpect(status().isOk());
        var authorization = command(sample, null, Action.AUTHORIZE, null, null);
        postOperation(sample, "authorization", authorization).andExpect(status().isOk());
        UUID line = sample.process().items().getFirst().id();
        var receipt = command(sample, line, Action.RECEIVE, null, null);
        postOperation(sample, "items/" + line + "/receipt", receipt).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"));
        assertEquals(ItemStatus.RECEIVED, returns.find(sample.order().id(), sample.process().id()).orElseThrow().items().stream()
                .filter(item -> item.id().equals(line)).findFirst().orElseThrow().status());
        assertTrue(operations.latest(sample.process().id(), line, Action.INSPECT).isEmpty());
        var inspection = command(sample, line, Action.INSPECT, "SELLABLE", receipt.id());
        postOperation(sample, "items/" + line + "/inspection", inspection).andExpect(status().isOk());
        SecurityContextHolder.getContext().setAuthentication(owner);
        assertEquals("HOLD_FOR_EVALUATION", service.get(sample.order().id(), sample.process().id()).items().stream()
                .filter(item -> item.itemId().equals(line)).findFirst().orElseThrow().effectiveResolution());
        var resolution = command(sample, line, Action.RESOLVE, "REFUND_DUE", inspection.id());
        postOperation(sample, "items/" + line + "/resolution", resolution).andExpect(status().isOk());
        assertEquals(5, count("SELECT COUNT(*) FROM orders.return_admin_operation WHERE order_id = ?", sample.order().id()));
        assertEquals(5, count("SELECT COUNT(*) FROM identity.audit_log WHERE action = 'RETURN_ADMIN_OPERATION' AND metadata->>'orderId' = ?",
                sample.order().id().toString()));
        assertEquals(1, count("SELECT COUNT(*) FROM identity.audit_log WHERE resource_id = ? AND user_id = ? AND metadata->>'previousItemStatus' = 'AWAITING_RETURN' AND metadata->>'newItemStatus' = 'RECEIVED'",
                receipt.id().toString(), ((IdentityPrincipal) owner.getPrincipal()).userId()));
        assertEquals(orderBefore, jdbc.queryForMap("SELECT * FROM orders.checkout_order WHERE id = ?", sample.order().id()));
        assertEquals(before, downstream());
        mvc.perform(get(path(sample)).with(authentication(owner))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/admin/orders/" + sample.order().id() + "/return-operations").with(authentication(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(5));
    }

    @Test void commandReplayIsExactStableAndIndependentOfSharedTracingCorrelation() {
        var sample = sample(3);
        UUID correlation = UUID.randomUUID();
        var review = command(sample, null, Action.REVIEW, null, null);
        var original = service.execute(review, correlation);
        run(sample, null, Action.AUTHORIZE, null, null);
        var anotherReview = command(sample, null, Action.REVIEW, null, null);
        service.execute(anotherReview, correlation);
        assertEquals(original, service.execute(review, UUID.randomUUID()));
        assertEquals(3, count("SELECT COUNT(*) FROM orders.return_admin_operation WHERE order_id = ?", sample.order().id()));
        assertEquals(2, count("SELECT COUNT(*) FROM orders.return_transition WHERE return_id = ? AND kind = 'REVIEW_STARTED' AND correlation_id = ?",
                sample.process().id(), correlation));
        var changed = new Command(review.id(), review.orderId(), review.returnId(), null, Action.REVIEW,
                review.expectedRevision(), UUID.randomUUID(), null, null, null, "Synthetic operational reason");
        assertThrows(ReturnConflictException.class, () -> service.execute(changed, correlation));
        var snapshot = returns.find(sample.order().id(), sample.process().id()).orElseThrow();
        assertEquals(ReturnProcess.Status.UNDER_REVIEW, snapshot.status());
        assertEquals(ItemStatus.AWAITING_RETURN, snapshot.items().getFirst().status());
    }

    @Test void customerMissingAuthorityWrongActionAndMissingCsrfAreDeniedBeforePayloadProcessing() throws Exception {
        var sample = sample(2);
        String[] suffixes = {"review", "authorization", "items/" + sample.process().items().getFirst().id() + "/receipt",
                "items/" + sample.process().items().getFirst().id() + "/inspection", "items/" + sample.process().items().getFirst().id() + "/resolution"};
        var customer = persistedAuthentication("CUSTOMER");
        for (String suffix : suffixes) {
            mvc.perform(post(path(sample) + "/" + suffix).with(authentication(customer)).with(csrf())
                    .contentType("application/json").content("malformed")).andExpect(status().isForbidden());
            mvc.perform(post(path(sample) + "/" + suffix).with(user("roleOnly").roles("OWNER")).with(csrf())
                    .contentType("application/json").content("malformed")).andExpect(status().isForbidden());
            mvc.perform(post(path(sample) + "/" + suffix).with(authentication(owner))
                    .contentType("application/json").content("{}")).andExpect(status().isForbidden());
        }
        mvc.perform(post(path(sample) + "/items/" + sample.process().items().getFirst().id() + "/receipt")
                .with(user("inspector").authorities(new SimpleGrantedAuthority("RETURN_INSPECT"))).with(csrf())
                .contentType("application/json").content("{}")).andExpect(status().isForbidden());
        mvc.perform(get(path(sample)).with(authentication(customer))).andExpect(status().isForbidden());
        assertEquals(0, count("SELECT COUNT(*) FROM orders.return_admin_operation WHERE order_id = ?", sample.order().id()));
        assertEquals(0, count("SELECT COUNT(*) FROM identity.role_permission rp JOIN identity.role r ON r.id = rp.role_id JOIN identity.permission p ON p.id=rp.permission_id WHERE r.code IN ('EMPLOYEE','MANAGER') AND p.code LIKE 'RETURN_%'"));
    }

    @Test void malformedMassAssignedCrossScopeAndStaleCommandsHaveDistinctErrors() throws Exception {
        var sample = sample(2);
        var command = command(sample, null, Action.AUTHORIZE, null, null);
        var body = body(command);
        body.put("actorId", UUID.randomUUID().toString());
        mvc.perform(post(path(sample) + "/authorization").with(authentication(owner)).with(csrf())
                .contentType("application/json").content(mapper.writeValueAsBytes(body)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("INVALID_RETURN_OPERATION"));
        for (String field : List.of("commandId", "expectedRevision", "evidenceId")) {
            var missing = body(command); missing.remove(field);
            mvc.perform(post(path(sample) + "/authorization").with(authentication(owner)).with(csrf())
                    .contentType("application/json").content(mapper.writeValueAsBytes(missing))).andExpect(status().isBadRequest());
        }
        var other = sample(2);
        mvc.perform(post(path(other) + "/items/" + sample.process().items().getFirst().id() + "/receipt")
                .with(authentication(owner)).with(csrf()).contentType("application/json")
                .content(mapper.writeValueAsBytes(body(command(other, sample.process().items().getFirst().id(), Action.RECEIVE, null, null)))))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("RETURN_NOT_FOUND"));
        run(sample, null, Action.REVIEW, null, null);
        postOperation(sample, "authorization", command).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("RETURN_OPERATION_CONFLICT"));
        assertEquals(1, count("SELECT COUNT(*) FROM orders.return_admin_operation WHERE order_id = ?", sample.order().id()));
    }

    @Test void receiptInspectionResolutionPrerequisitesAndStableObligationsAreProtected() {
        var sample = sample(2);
        UUID line = sample.process().items().getFirst().id();
        assertThrows(ReturnConflictException.class, () -> run(sample, line, Action.RECEIVE, null, null));
        run(sample, null, Action.AUTHORIZE, null, null);
        assertThrows(ReturnConflictException.class, () -> run(sample, line, Action.INSPECT, "SELLABLE", UUID.randomUUID()));
        var receipt = run(sample, line, Action.RECEIVE, null, null);
        var firstInspection = run(sample, line, Action.INSPECT, "HOLD_FOR_EVALUATION", receipt.command().id());
        var stale = command(sample, line, Action.RESOLVE, "HOLD_FOR_EVALUATION", firstInspection.command().id());
        run(sample, line, Action.RESOLVE, "HOLD_FOR_EVALUATION", firstInspection.command().id());
        var finalInspection = run(sample, line, Action.INSPECT, "NOT_SELLABLE", receipt.command().id());
        assertNull(service.get(sample.order().id(), sample.process().id()).items().getFirst().resolution());
        assertThrows(ReturnConflictException.class, () -> service.execute(stale, UUID.randomUUID()));
        assertThrows(ReturnConflictException.class, () -> run(sample, line, Action.RESOLVE, "REFUND_DUE", firstInspection.command().id()));
        run(sample, line, Action.RESOLVE, "REFUND_DUE", finalInspection.command().id());
        assertThrows(ReturnConflictException.class, () -> run(sample, line, Action.RESOLVE, "HOLD_FOR_EVALUATION", finalInspection.command().id()));
        assertThrows(ReturnConflictException.class, () -> run(sample, line, Action.INSPECT, "SELLABLE", receipt.command().id()));
        assertThrows(IllegalArgumentException.class, () -> command(sample, line, Action.RESOLVE, "NO_REFUND", finalInspection.command().id()));
        assertThrows(IllegalArgumentException.class, () -> command(sample, line, Action.INSPECT, "FORGED", receipt.command().id()));
    }

    @Test void exceptionalArrivalsPreserveStateAndQuantitiesAndGuardPreviouslyWithdrawnLines() {
        var sample = sample(2, 3);
        var first = sample.process().items().getFirst();
        var second = sample.process().items().getLast();
        var initial = returns.find(sample.order().id(), sample.process().id()).orElseThrow();
        arrival(sample, first.id(), ArrivalLink.CONFIRMED);
        assertEquals(initial, returns.find(sample.order().id(), sample.process().id()).orElseThrow());
        assertThrows(ReturnConflictException.class, () -> returns.withdrawItem(sample.order().id(), initial.id(), first.id(), sample.order().customerId(),
                proof(first), transition()));
        run(sample, null, Action.AUTHORIZE, null, null);
        returns.withdrawItem(sample.order().id(), initial.id(), second.id(), sample.order().customerId(), proof(second), transition());
        var before = returns.find(sample.order().id(), initial.id()).orElseThrow();
        arrival(sample, second.id(), ArrivalLink.CONFIRMED);
        assertEquals(before, returns.find(sample.order().id(), initial.id()).orElseThrow());
        assertThrows(ReturnConflictException.class, () -> returns.withdrawItem(sample.order().id(), initial.id(), first.id(), sample.order().customerId(),
                Map.of(first.id(), evidence(first), second.id(), evidence(second)), transition()));
        var later = sample(2, 3);
        var retired = later.process().items().getFirst();
        var remaining = later.process().items().getLast();
        run(later, null, Action.AUTHORIZE, null, null);
        returns.withdrawItem(later.order().id(), later.process().id(), retired.id(), later.order().customerId(), proof(retired), transition());
        arrival(later, retired.id(), ArrivalLink.CONFIRMED);
        assertEquals(ReturnProcess.Status.UNDER_REVIEW, returns.withdrawItem(later.order().id(), later.process().id(), remaining.id(),
                later.order().customerId(), Map.of(retired.id(), evidence(retired), remaining.id(), evidence(remaining)), transition()).status());
    }

    @Test void uncertainAndUnmatchedArrivalsAreVisibleWithoutInferringReceiptOrReopeningClosedReturn() {
        var sample = sample(2);
        var line = sample.process().items().getFirst();
        var before = returns.find(sample.order().id(), sample.process().id()).orElseThrow();
        arrival(sample, null, ArrivalLink.UNCERTAIN);
        assertEquals(before, returns.find(sample.order().id(), sample.process().id()).orElseThrow());
        assertThrows(ReturnConflictException.class, () -> returns.withdraw(sample.order().id(), before.id(), sample.order().customerId(), proof(line), transition()));
        var other = sample(2);
        var otherLine = other.process().items().getFirst();
        returns.withdraw(other.order().id(), other.process().id(), other.order().customerId(), proof(otherLine), transition());
        var closed = returns.find(other.order().id(), other.process().id()).orElseThrow();
        arrival(other, otherLine.id(), ArrivalLink.CONFIRMED);
        assertEquals(closed, returns.find(other.order().id(), closed.id()).orElseThrow());
        var unlinked = new Command(UUID.randomUUID(), sample.order().id(), null, null, Action.REPORT_ARRIVAL,
                operations.revision(sample.order().id()), UUID.randomUUID(), null, ArrivalLink.UNMATCHED, null, "Synthetic operational reason");
        service.execute(unlinked, UUID.randomUUID());
        assertEquals(2, service.page(sample.order().id(), 0).items().size());
    }

    @Test void auditFailureRollsBackReceiptAndDiaryWithoutPartialWrites() {
        var sample = sample(2);
        UUID line = sample.process().items().getFirst().id();
        run(sample, null, Action.AUTHORIZE, null, null);
        var before = operations.revision(sample.order().id());
        doThrow(new IllegalStateException("Injected audit failure")).when(audit).record(any());
        assertThrows(IllegalStateException.class, () -> run(sample, line, Action.RECEIVE, null, null));
        assertEquals(before, operations.revision(sample.order().id()));
        assertTrue(operations.latest(sample.process().id(), line, Action.RECEIVE).isEmpty());
        assertEquals(ItemStatus.AWAITING_RETURN, returns.find(sample.order().id(), sample.process().id()).orElseThrow().items().getFirst().status());
    }

    @Test void duplicateReceiptCommandsOnSameOrderSerializeAndReplayExactlyOnce() throws Exception {
        var sample = sample(2);
        run(sample, null, Action.AUTHORIZE, null, null);
        var command = command(sample, sample.process().items().getFirst().id(), Action.RECEIVE, null, null);
        var start = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            Callable<ReturnOperation> task = () -> asOwner(() -> { await(start); return service.execute(command, UUID.randomUUID()); });
            var one = workers.submit(task); var two = workers.submit(task); start.countDown();
            assertEquals(one.get(15, TimeUnit.SECONDS), two.get(15, TimeUnit.SECONDS));
        }
        assertEquals(1, count("SELECT COUNT(*) FROM identity.audit_log WHERE resource_id = ?", command.id().toString()));
    }

    @Test void sameCommandIdAcrossOrdersRejectsUniqueConflictAndRollsBackLosingTransition() throws Exception {
        var first = sample(2); var second = sample(3);
        var original = command(first, null, Action.REVIEW, null, null);
        var other = command(second, null, Action.REVIEW, null, null);
        var conflict = new Command(original.id(), other.orderId(), other.returnId(), null, Action.REVIEW,
                other.expectedRevision(), other.evidenceId(), null, null, null, "Synthetic operational reason");
        var locked = new CountDownLatch(1); var release = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var winner = workers.submit(() -> asOwner(() -> new TransactionTemplate(manager).execute(tx -> {
                var result = service.execute(original, UUID.randomUUID()); locked.countDown(); await(release); return result;
            })));
            try {
                await(locked);
                var loser = workers.submit(() -> asOwner(() -> service.execute(conflict, UUID.randomUUID())));
                assertThrows(TimeoutException.class, () -> loser.get(200, TimeUnit.MILLISECONDS));
                release.countDown(); winner.get(15, TimeUnit.SECONDS);
                assertInstanceOf(ReturnConflictException.class, assertThrows(ExecutionException.class, () -> loser.get(15, TimeUnit.SECONDS)).getCause());
            } finally { release.countDown(); }
        }
        assertEquals(second.process(), returns.find(second.order().id(), second.process().id()).orElseThrow());
        assertEquals(1, count("SELECT COUNT(*) FROM orders.return_transition WHERE return_id = ?", second.process().id()));
    }

    @Test void receiptAndWithdrawalUseSameRootLockAndRejectTheStaleContender() throws Exception {
        var sample = sample(2);
        run(sample, null, Action.AUTHORIZE, null, null);
        var line = sample.process().items().getFirst();
        var receipt = command(sample, line.id(), Action.RECEIVE, null, null);
        var locked = new CountDownLatch(1); var release = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var withdraw = workers.submit(() -> new TransactionTemplate(manager).execute(tx -> {
                var result = returns.withdraw(sample.order().id(), sample.process().id(), sample.order().customerId(), proof(line), transition());
                locked.countDown(); await(release); return result;
            }));
            try {
                await(locked);
                var receive = workers.submit(() -> asOwner(() -> service.execute(receipt, UUID.randomUUID())));
                assertThrows(TimeoutException.class, () -> receive.get(200, TimeUnit.MILLISECONDS));
                release.countDown(); withdraw.get(15, TimeUnit.SECONDS);
                assertInstanceOf(ReturnConflictException.class, assertThrows(ExecutionException.class, () -> receive.get(15, TimeUnit.SECONDS)).getCause());
            } finally { release.countDown(); }
        }
        assertTrue(operations.find(receipt.id()).isEmpty());
    }

    @Test void committedArrivalPreventsWaitingWithdrawalFromAcceptingSyntheticAbsence() throws Exception {
        var sample = sample(2);
        var line = sample.process().items().getFirst();
        var locked = new CountDownLatch(1); var release = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var arrival = workers.submit(() -> asOwner(() -> new TransactionTemplate(manager).execute(tx -> {
                arrival(sample, line.id(), ArrivalLink.CONFIRMED); locked.countDown(); await(release); return true;
            })));
            try {
                await(locked);
                var withdrawal = workers.submit(() -> returns.withdraw(sample.order().id(), sample.process().id(),
                        sample.order().customerId(), proof(line), transition()));
                assertThrows(TimeoutException.class, () -> withdrawal.get(200, TimeUnit.MILLISECONDS));
                release.countDown(); arrival.get(15, TimeUnit.SECONDS);
                assertInstanceOf(ReturnConflictException.class,
                        assertThrows(ExecutionException.class, () -> withdrawal.get(15, TimeUnit.SECONDS)).getCause());
            } finally { release.countDown(); }
        }
        assertEquals(sample.process(), returns.find(sample.order().id(), sample.process().id()).orElseThrow());
    }

    @Test void databasePreservesOperationalFactsAndRejectsCrossLinePrerequisites() {
        var sample = sample(2, 3);
        run(sample, null, Action.AUTHORIZE, null, null);
        var first = sample.process().items().getFirst();
        var second = sample.process().items().getLast();
        var receipt = run(sample, first.id(), Action.RECEIVE, null, null);
        var inspect = command(sample, second.id(), Action.INSPECT, "SELLABLE", receipt.command().id());
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class,
                () -> new TransactionTemplate(manager).executeWithoutResult(tx -> operations.append(inspect,
                        ((IdentityPrincipal) owner.getPrincipal()).userId(), UUID.randomUUID())));
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class,
                () -> jdbc.update("UPDATE orders.return_admin_operation SET evidence_id = ? WHERE id = ?", UUID.randomUUID(), receipt.command().id()));
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class,
                () -> jdbc.update("DELETE FROM orders.return_admin_operation WHERE id = ?", receipt.command().id()));
        assertEquals(receipt, operations.find(receipt.command().id()).orElseThrow());
    }

    private org.springframework.test.web.servlet.ResultActions postOperation(Sample sample, String suffix, Command command) throws Exception {
        return mvc.perform(post(path(sample) + "/" + suffix).with(authentication(owner)).with(csrf())
                .contentType("application/json").content(mapper.writeValueAsBytes(body(command))));
    }
    private Map<String, Object> body(Command command) {
        var result = new LinkedHashMap<String, Object>();
        result.put("reason", command.reason());
        result.put("commandId", command.id()); result.put("expectedRevision", command.expectedRevision()); result.put("evidenceId", command.evidenceId());
        if (command.result() != null) result.put("result", command.result());
        if (command.prerequisiteId() != null) result.put("prerequisiteId", command.prerequisiteId());
        return result;
    }
    private static String path(Sample sample) { return "/api/v1/admin/orders/" + sample.order().id() + "/returns/" + sample.process().id(); }
    private Command command(Sample sample, UUID itemId, Action action, String result, UUID prior) {
        return new Command(UUID.randomUUID(), sample.order().id(), sample.process().id(), itemId, action,
                operations.revision(sample.order().id()), UUID.randomUUID(), result, null, prior, "Synthetic operational reason");
    }
    private ReturnOperation run(Sample sample, UUID itemId, Action action, String result, UUID prior) {
        SecurityContextHolder.getContext().setAuthentication(owner);
        return service.execute(command(sample, itemId, action, result, prior), UUID.randomUUID());
    }
    private void arrival(Sample sample, UUID itemId, ArrivalLink link) {
        service.execute(new Command(UUID.randomUUID(), sample.order().id(), sample.process().id(), itemId, Action.REPORT_ARRIVAL,
                operations.revision(sample.order().id()), UUID.randomUUID(), null, link, null, "Synthetic operational reason"), UUID.randomUUID());
    }
    private Sample sample(long... quantities) {
        var order = ReturnOrderFixture.insert(jdbc, true, quantities);
        var items = new ArrayList<ReturnStore.RequestedItem>();
        for (int i = 0; i < quantities.length; i++) items.add(order.request(i, quantities[i]));
        var process = returns.open(order.id(), UUID.randomUUID(), order.customerId(), ReturnProcess.Category.COMMERCIAL, items, transition());
        return new Sample(order, process);
    }
    private ReturnStore.Transition transition() { return new ReturnStore.Transition(((IdentityPrincipal) owner.getPrincipal()).userId(), UUID.randomUUID()); }
    private static ReturnStore.PhysicalEvidence evidence(ReturnProcess.Item item) { return new ReturnStore.PhysicalEvidence(UUID.randomUUID(), item.id(), ReturnStore.PhysicalFinding.ABSENCE_VERIFIED); }
    private static Map<UUID, ReturnStore.PhysicalEvidence> proof(ReturnProcess.Item item) { return Map.of(item.id(), evidence(item)); }
    private int count(String sql, Object... args) { return jdbc.queryForObject(sql, Integer.class, args); }
    private Authentication persistedAuthentication(String role) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO identity.app_user(id,email,password_hash,active,created_at,updated_at) VALUES (?,?,'synthetic-test-hash',true,now(),now())", id, id + "@example.test");
        jdbc.update("INSERT INTO identity.user_role(user_id,role_id) SELECT ?,id FROM identity.role WHERE code = ?", id, role);
        var principal = IdentityPrincipal.from(users.findById(id).orElseThrow(), Clock.systemUTC()).withoutCredentials();
        return UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities());
    }
    private <T> T asOwner(Callable<T> action) throws Exception {
        SecurityContextHolder.getContext().setAuthentication(owner);
        try { return action.call(); } finally { SecurityContextHolder.clearContext(); }
    }
    private static void await(CountDownLatch latch) {
        try { if (!latch.await(15, TimeUnit.SECONDS)) throw new IllegalStateException("Test latch timed out"); }
        catch (InterruptedException failure) { Thread.currentThread().interrupt(); throw new IllegalStateException(failure); }
    }
    private Map<String, String> downstream() {
        var tables = jdbc.queryForList("SELECT table_schema || '.' || table_name FROM information_schema.tables WHERE table_schema IN ('catalog','payment','messaging') AND table_type = 'BASE TABLE' ORDER BY 1", String.class);
        var result = new TreeMap<String, String>();
        tables.add("public.event_publication");
        for (String table : tables) result.put(table, jdbc.queryForObject("SELECT COALESCE(md5(string_agg(to_jsonb(t)::text, '' ORDER BY to_jsonb(t)::text)), md5('')) FROM " + table + " t", String.class));
        return result;
    }
    private record Sample(ReturnOrderFixture.Fixture order, ReturnProcess process) {}
}
