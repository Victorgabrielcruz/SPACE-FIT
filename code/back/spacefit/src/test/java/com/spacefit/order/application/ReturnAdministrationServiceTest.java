package com.spacefit.order.application;

import com.spacefit.order.application.port.ReturnAdministrationStore;
import com.spacefit.order.application.port.ReturnStore;
import com.spacefit.order.domain.ReturnOperation;
import com.spacefit.order.domain.ReturnOperation.Action;
import com.spacefit.order.domain.ReturnOperation.ArrivalLink;
import com.spacefit.order.domain.ReturnOperation.Command;
import com.spacefit.order.domain.ReturnOperation.Revision;
import com.spacefit.shared.AuditApi;
import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReturnAdministrationServiceTest {
    @Test
    void factualReasonsAreRequiredBoundedAndRejectBlankOrControlCharacters() {
        var inspection = command(Action.INSPECT);
        var resolution = command(Action.RESOLVE);
        var holdInspection = new Command(inspection.id(), inspection.orderId(), inspection.returnId(), inspection.itemId(),
                Action.INSPECT, inspection.expectedRevision(), inspection.evidenceId(), "HOLD_FOR_EVALUATION", null,
                inspection.prerequisiteId(), "Awaiting physical evaluation");
        var holdResolution = new Command(resolution.id(), resolution.orderId(), resolution.returnId(), resolution.itemId(),
                Action.RESOLVE, resolution.expectedRevision(), resolution.evidenceId(), "HOLD_FOR_EVALUATION", null,
                resolution.prerequisiteId(), "Awaiting supported resolution");
        for (var command : java.util.List.of(command(Action.REVIEW), command(Action.REPORT_ARRIVAL), holdInspection, holdResolution)) {
            for (String invalid : java.util.Arrays.asList(null, "", "   ", " padded ", "line\nbreak", "control\u0001", "x".repeat(281))) {
                assertThrows(IllegalArgumentException.class, () -> withReason(command, invalid));
            }
            assertEquals("x".repeat(280), withReason(command, "x".repeat(280)).reason());
        }
    }

    private static Command withReason(Command command, String reason) {
        return new Command(command.id(), command.orderId(), command.returnId(), command.itemId(), command.action(),
                command.expectedRevision(), command.evidenceId(), command.result(), command.arrivalLink(), command.prerequisiteId(), reason);
    }

    private final ReturnStore returns = mock(ReturnStore.class);
    private final ReturnAdministrationStore operations = mock(ReturnAdministrationStore.class);
    private final CurrentActor actors = mock(CurrentActor.class);
    private final AuditApi audit = mock(AuditApi.class);
    private final ReturnAdministrationService service = new ReturnAdministrationService(returns, operations, actors, audit);

    @Test
    void everyAdministrativeActionRequiresItsOwnAuthorityBeforeLocking() {
        for (Action action : Action.values()) {
            var command = command(action);
            when(actors.find()).thenReturn(Optional.of(new CurrentActorView(id(), Set.of("ORDER_UPDATE_STATUS"))));
            assertThrows(AccessDeniedException.class, () -> service.execute(command, id()), action.name());
        }
        verifyNoInteractions(operations, returns, audit);
    }

    @Test
    void missingActionAuthorityInPostLockContextRejectsWithoutWriting() {
        var command = command(Action.RECEIVE);
        UUID actorId = id();
        when(actors.find()).thenReturn(
                Optional.of(new CurrentActorView(actorId, Set.of("RETURN_RECEIVE"))),
                Optional.of(new CurrentActorView(actorId, Set.of("RETURN_INSPECT"))));

        assertThrows(AccessDeniedException.class, () -> service.execute(command, id()));

        verify(operations).lockOrder(command.orderId());
        verifyNoMoreInteractions(operations);
        verifyNoInteractions(returns, audit);
    }

    @Test
    void changedActorInPostLockContextRejectsWithoutWriting() {
        var command = command(Action.REVIEW);
        when(actors.find()).thenReturn(
                Optional.of(new CurrentActorView(id(), Set.of("RETURN_REVIEW"))),
                Optional.of(new CurrentActorView(id(), Set.of("RETURN_REVIEW"))));

        assertThrows(AccessDeniedException.class, () -> service.execute(command, id()));

        verify(operations).lockOrder(command.orderId());
        verifyNoMoreInteractions(operations);
        verifyNoInteractions(returns, audit);
    }

    @Test
    void exactReplayReturnsOriginalFactWithoutReevaluatingStateOrWritingAudit() {
        var command = command(Action.REVIEW);
        UUID actorId = id();
        var original = new ReturnOperation(18, command, actorId, id(), Instant.EPOCH, new Revision(13, 18));
        when(actors.find()).thenReturn(Optional.of(new CurrentActorView(actorId, Set.of("RETURN_REVIEW"))));
        when(operations.find(command.id())).thenReturn(Optional.of(original));

        assertSame(original, service.execute(command, id()));

        verify(operations).lockOrder(command.orderId());
        verify(operations).find(command.id());
        verifyNoMoreInteractions(operations);
        verifyNoInteractions(returns, audit);
    }

    @Test
    void commandIdentityRejectsChangedEvidenceAndDifferentActorOnReplay() {
        var originalCommand = command(Action.REVIEW);
        UUID originalActor = id();
        var original = new ReturnOperation(18, originalCommand, originalActor, id(), Instant.EPOCH, new Revision(13, 18));
        when(operations.find(originalCommand.id())).thenReturn(Optional.of(original));
        when(actors.find()).thenReturn(Optional.of(new CurrentActorView(originalActor, Set.of("RETURN_REVIEW"))));
        var changedEvidence = new Command(originalCommand.id(), originalCommand.orderId(), originalCommand.returnId(), null,
                Action.REVIEW, originalCommand.expectedRevision(), id(), null, null, null, "Synthetic operational reason");
        assertThrows(ReturnConflictException.class, () -> service.execute(changedEvidence, id()));

        when(actors.find()).thenReturn(Optional.of(new CurrentActorView(id(), Set.of("RETURN_REVIEW"))));
        assertThrows(ReturnConflictException.class, () -> service.execute(originalCommand, id()));

        verify(operations, never()).append(any(), any(), any());
        verifyNoInteractions(returns, audit);
    }

    @Test
    void requiredCommandFieldsRejectNullWithInputValidationErrors() {
        var valid = command(Action.REVIEW);
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(null, valid.orderId(), valid.returnId(), null,
                        Action.REVIEW, valid.expectedRevision(), valid.evidenceId(), null, null, null, "Synthetic operational reason")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(id(), null, valid.returnId(), null,
                        Action.REVIEW, valid.expectedRevision(), valid.evidenceId(), null, null, null, "Synthetic operational reason")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(id(), valid.orderId(), null, null,
                        Action.REVIEW, valid.expectedRevision(), valid.evidenceId(), null, null, null, "Synthetic operational reason")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(id(), valid.orderId(), valid.returnId(), null,
                        null, valid.expectedRevision(), valid.evidenceId(), null, null, null, "Synthetic operational reason")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(id(), valid.orderId(), valid.returnId(), null,
                        Action.REVIEW, null, valid.evidenceId(), null, null, null, "Synthetic operational reason")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(id(), valid.orderId(), valid.returnId(), null,
                        Action.REVIEW, valid.expectedRevision(), null, null, null, null, "Synthetic operational reason")));
    }

    @Test
    void actionSpecificFieldsAndUnsupportedResultsAreRejected() {
        UUID order = id(), process = id(), item = id(), evidence = id(), prior = id();
        var revision = new Revision(0, 0);
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(id(), order, process, item,
                        Action.REVIEW, revision, evidence, null, null, null, "Synthetic operational reason")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(id(), order, process, null,
                        Action.RECEIVE, revision, evidence, null, null, null, "Synthetic operational reason")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(id(), order, process, item,
                        Action.RECEIVE, revision, evidence, "RECEIVED", null, null, "Synthetic operational reason")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(id(), order, process, item,
                        Action.INSPECT, revision, evidence, "SELLABLE", null, null, "Synthetic operational reason")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(id(), order, process, item,
                        Action.INSPECT, revision, evidence, "FORGED", null, prior, "Synthetic operational reason")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(id(), order, process, item,
                        Action.INSPECT, revision, evidence, null, null, prior, "Synthetic operational reason")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(id(), order, process, item,
                        Action.RESOLVE, revision, evidence, "NO_REFUND", null, prior, "Synthetic operational reason")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(id(), order, process, item,
                        Action.RESOLVE, revision, evidence, null, null, prior, "Synthetic operational reason")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(id(), order, process, null,
                        Action.REPORT_ARRIVAL, revision, evidence, null, ArrivalLink.CONFIRMED, null, "Synthetic operational reason")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Command(id(), order, process, item,
                        Action.REPORT_ARRIVAL, revision, evidence, null, ArrivalLink.UNCERTAIN, null, "Synthetic operational reason")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Revision(-1, 0)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Revision(0, -1)));
    }

    private static Command command(Action action) {
        UUID item = switch (action) {
            case RECEIVE, INSPECT, RESOLVE -> id();
            default -> null;
        };
        String result = switch (action) {
            case INSPECT -> "SELLABLE";
            case RESOLVE -> "HOLD_FOR_EVALUATION";
            default -> null;
        };
        UUID prior = action == Action.INSPECT || action == Action.RESOLVE ? id() : null;
        return new Command(id(), id(), id(), item, action, new Revision(0, 0), id(), result,
                action == Action.REPORT_ARRIVAL ? ArrivalLink.UNMATCHED : null, prior, "Synthetic operational reason");
    }

    private static UUID id() { return UUID.randomUUID(); }
}
