package com.spacefit.order.application;

import com.spacefit.order.application.port.ReturnAdministrationStore;
import com.spacefit.order.application.port.ReturnStore;
import com.spacefit.order.domain.ReturnOperation;
import com.spacefit.order.domain.ReturnOperation.*;
import com.spacefit.order.domain.ReturnProcess;
import com.spacefit.order.domain.ReturnProcess.ItemStatus;
import com.spacefit.shared.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class ReturnAdministrationService {
    private final ReturnStore returns;
    private final ReturnAdministrationStore operations;
    private final CurrentActor actors;
    private final AuditApi audit;

    public ReturnAdministrationService(ReturnStore returns, ReturnAdministrationStore operations, CurrentActor actors, AuditApi audit) {
        this.returns = returns;
        this.operations = operations;
        this.actors = actors;
        this.audit = audit;
    }

    public record ItemFacts(UUID itemId, ReturnOperation receipt, ReturnOperation inspection, ReturnOperation resolution,
                            String effectiveResolution) {}
    public record Snapshot(ReturnProcess process, Revision revision, List<ItemFacts> items) {}
    public record OperationPage(List<ReturnOperation> items, long nextCursor) {}

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Snapshot get(UUID orderId, UUID returnId) {
        var actor = actor("RETURN_READ_ADMIN");
        operations.lockOrder(orderId);
        sameActor(actor, "RETURN_READ_ADMIN");
        var process = process(orderId, returnId);
        var facts = process.items().stream().map(item -> {
            var receipt = operations.latest(returnId, item.id(), Action.RECEIVE).orElse(null);
            var inspection = operations.latest(returnId, item.id(), Action.INSPECT).orElse(null);
            var resolution = operations.latest(returnId, item.id(), Action.RESOLVE).orElse(null);
            if (resolution != null && (inspection == null
                    || !resolution.command().prerequisiteId().equals(inspection.command().id()))) resolution = null;
            return new ItemFacts(item.id(), receipt, inspection, resolution,
                    resolution != null ? resolution.command().result() : inspection != null ? "HOLD_FOR_EVALUATION" : null);
        }).toList();
        return new Snapshot(process, operations.revision(orderId), facts);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OperationPage page(UUID orderId, long after) {
        if (after < 0) throw new IllegalArgumentException("Invalid operation cursor");
        var actor = actor("RETURN_READ_ADMIN");
        operations.lockOrder(orderId);
        sameActor(actor, "RETURN_READ_ADMIN");
        var page = operations.page(orderId, after);
        return new OperationPage(page, page.isEmpty() ? after : page.getLast().sequence());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReturnOperation execute(Command command, UUID correlationId) {
        Objects.requireNonNull(correlationId);
        var actor = actor(command.action().authority());
        operations.lockOrder(command.orderId());
        actor = sameActor(actor, command.action().authority());
        var replay = operations.find(command.id());
        if (replay.isPresent()) {
            if (!replay.get().command().equals(command) || !replay.get().actorId().equals(actor.userId())) {
                throw new ReturnConflictException("Command identity already has different contents");
            }
            return replay.get();
        }
        if (!operations.revision(command.orderId()).equals(command.expectedRevision())) {
            throw new ReturnConflictException("Return revision is stale");
        }
        var previous = command.returnId() == null ? null : process(command.orderId(), command.returnId());
        apply(command, previous, actor.userId(), correlationId);
        var result = operations.append(command, actor.userId(), correlationId);
        var metadata = new LinkedHashMap<String, String>();
        metadata.put("orderId", command.orderId().toString());
        metadata.put("action", command.action().name());
        metadata.put("evidenceId", command.evidenceId().toString());
        metadata.put("previousStatus", previous == null ? "UNLINKED" : previous.status().name());
        var current = command.returnId() == null ? null : process(command.orderId(), command.returnId());
        metadata.put("newStatus", current == null ? "UNLINKED" : current.status().name());
        if (current != null) metadata.put("returnId", current.id().toString());
        if (command.itemId() != null) {
            metadata.put("returnItemId", command.itemId().toString());
            metadata.put("previousItemStatus", item(previous, command.itemId()).status().name());
            metadata.put("newItemStatus", item(current, command.itemId()).status().name());
        }
        if (command.result() != null) metadata.put("result", command.result());
        audit.record(new AuditCommand(actor.userId(), "RETURN_ADMIN_OPERATION", "RETURN_OPERATION", command.id().toString(),
                correlationId, metadata));
        return result;
    }

    private void apply(Command command, ReturnProcess process, UUID actorId, UUID correlationId) {
        var transition = new ReturnStore.Transition(actorId, correlationId);
        switch (command.action()) {
            case REVIEW -> returns.startReview(command.orderId(), command.returnId(), command.evidenceId(), transition);
            case AUTHORIZE -> {
                if (process.items().stream().noneMatch(item -> item.status() == ItemStatus.REQUESTED)) {
                    throw new ReturnConflictException("No active requested line remains to authorize");
                }
                returns.authorize(command.orderId(), command.returnId(), transition);
            }
            case REPORT_ARRIVAL -> {
                if (command.arrivalLink() == ArrivalLink.CONFIRMED) {
                    var item = item(process, command.itemId());
                    if (item.status() != ItemStatus.REQUESTED && item.status() != ItemStatus.WITHDRAWN) {
                        throw new ReturnConflictException("Active authorized line requires the formal receipt flow");
                    }
                }
            }
            case RECEIVE -> {
                var item = item(process, command.itemId());
                if (item.status() != ItemStatus.AWAITING_RETURN) throw new ReturnConflictException("Line is not awaiting receipt");
                operations.receive(command.returnId(), command.itemId());
            }
            case INSPECT -> {
                requireReceived(process, command.itemId());
                prerequisite(command, Action.RECEIVE);
                var inspection = operations.latest(command.returnId(), command.itemId(), Action.INSPECT);
                if (inspection.isPresent() && !"HOLD_FOR_EVALUATION".equals(inspection.get().command().result())) {
                    throw new ReturnConflictException("Stable inspection cannot be rewritten");
                }
                requireNoFinalResolution(command);
            }
            case RESOLVE -> {
                requireReceived(process, command.itemId());
                var inspection = prerequisite(command, Action.INSPECT);
                if ("REFUND_DUE".equals(command.result()) && "HOLD_FOR_EVALUATION".equals(inspection.command().result())) {
                    throw new ReturnConflictException("Physical evaluation is still pending");
                }
                requireNoFinalResolution(command);
            }
        }
    }

    private ReturnOperation prerequisite(Command command, Action action) {
        var prior = operations.latest(command.returnId(), command.itemId(), action)
                .orElseThrow(() -> new ReturnConflictException("Required Return fact is absent"));
        if (!prior.command().id().equals(command.prerequisiteId())) throw new ReturnConflictException("Prerequisite is stale");
        return prior;
    }

    private void requireNoFinalResolution(Command command) {
        operations.latest(command.returnId(), command.itemId(), Action.RESOLVE).ifPresent(prior -> {
            if (!"HOLD_FOR_EVALUATION".equals(prior.command().result())) {
                throw new ReturnConflictException("Stable resolution requires a separate compensating flow");
            }
        });
    }

    private static ReturnProcess.Item item(ReturnProcess process, UUID itemId) {
        return process.items().stream().filter(item -> item.id().equals(itemId)).findFirst().orElseThrow(ReturnNotFoundException::new);
    }

    private static void requireReceived(ReturnProcess process, UUID itemId) {
        if (item(process, itemId).status() != ItemStatus.RECEIVED) throw new ReturnConflictException("Line was not received");
    }

    private ReturnProcess process(UUID orderId, UUID returnId) {
        return returns.find(orderId, returnId).orElseThrow(ReturnNotFoundException::new);
    }

    private CurrentActorView actor(String authority) {
        return actors.find().filter(value -> value.hasAuthority(authority))
                .orElseThrow(() -> new AccessDeniedException("Return action authority required"));
    }

    private CurrentActorView sameActor(CurrentActorView before, String authority) {
        var current = actor(authority);
        if (!current.userId().equals(before.userId())) throw new AccessDeniedException("Actor changed while awaiting Order lock");
        return current;
    }
}
