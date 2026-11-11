package com.spacefit.order.api;

import com.spacefit.order.application.ReturnAdministrationService;
import com.spacefit.order.domain.ReturnOperation;
import com.spacefit.order.domain.ReturnOperation.*;
import com.spacefit.shared.CorrelationContext;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/orders/{orderId}")
public class ReturnAdministrationController {
    private final ReturnAdministrationService service;
    private final CorrelationContext correlation;

    public ReturnAdministrationController(ReturnAdministrationService service, CorrelationContext correlation) {
        this.service = service;
        this.correlation = correlation;
    }

    public record Request(UUID commandId, Revision expectedRevision, UUID evidenceId, String result, UUID prerequisiteId, String reason) {}
    public record ArrivalRequest(UUID commandId, Revision expectedRevision, UUID evidenceId,
                                 UUID returnId, UUID itemId, ArrivalLink link, String reason) {}

    @GetMapping("/returns/{returnId}")
    @PreAuthorize("hasAuthority('RETURN_READ_ADMIN')")
    public ResponseEntity<ReturnAdministrationService.Snapshot> get(@PathVariable UUID orderId, @PathVariable UUID returnId) {
        return response(service.get(orderId, returnId));
    }

    @GetMapping("/return-operations")
    @PreAuthorize("hasAuthority('RETURN_READ_ADMIN')")
    public ResponseEntity<ReturnAdministrationService.OperationPage> page(@PathVariable UUID orderId,
                                                                         @RequestParam(defaultValue = "0") long after) {
        return response(service.page(orderId, after));
    }

    @PostMapping("/returns/{returnId}/review")
    @PreAuthorize("hasAuthority('RETURN_REVIEW')")
    public ResponseEntity<ReturnOperation> review(@PathVariable UUID orderId, @PathVariable UUID returnId, @RequestBody Request body) {
        return execute(orderId, returnId, null, Action.REVIEW, body);
    }

    @PostMapping("/returns/{returnId}/authorization")
    @PreAuthorize("hasAuthority('RETURN_AUTHORIZE')")
    public ResponseEntity<ReturnOperation> authorize(@PathVariable UUID orderId, @PathVariable UUID returnId, @RequestBody Request body) {
        return execute(orderId, returnId, null, Action.AUTHORIZE, body);
    }

    @PostMapping("/returns/{returnId}/items/{itemId}/receipt")
    @PreAuthorize("hasAuthority('RETURN_RECEIVE')")
    public ResponseEntity<ReturnOperation> receive(@PathVariable UUID orderId, @PathVariable UUID returnId,
                                                @PathVariable UUID itemId, @RequestBody Request body) {
        return execute(orderId, returnId, itemId, Action.RECEIVE, body);
    }

    @PostMapping("/returns/{returnId}/items/{itemId}/inspection")
    @PreAuthorize("hasAuthority('RETURN_INSPECT')")
    public ResponseEntity<ReturnOperation> inspect(@PathVariable UUID orderId, @PathVariable UUID returnId,
                                                @PathVariable UUID itemId, @RequestBody Request body) {
        return execute(orderId, returnId, itemId, Action.INSPECT, body);
    }

    @PostMapping("/returns/{returnId}/items/{itemId}/resolution")
    @PreAuthorize("hasAuthority('RETURN_RESOLVE')")
    public ResponseEntity<ReturnOperation> resolve(@PathVariable UUID orderId, @PathVariable UUID returnId,
                                                @PathVariable UUID itemId, @RequestBody Request body) {
        return execute(orderId, returnId, itemId, Action.RESOLVE, body);
    }

    @PostMapping("/return-arrivals")
    @PreAuthorize("hasAuthority('RETURN_REPORT_ARRIVAL')")
    public ResponseEntity<ReturnOperation> arrival(@PathVariable UUID orderId, @RequestBody ArrivalRequest body) {
        return response(service.execute(new Command(body.commandId(), orderId, body.returnId(), body.itemId(), Action.REPORT_ARRIVAL,
                body.expectedRevision(), body.evidenceId(), null, body.link(), null, body.reason()), correlation.correlationId()));
    }

    private ResponseEntity<ReturnOperation> execute(UUID orderId, UUID returnId, UUID itemId, Action action, Request body) {
        return response(service.execute(new Command(body.commandId(), orderId, returnId, itemId, action, body.expectedRevision(),
                body.evidenceId(), body.result(), null, body.prerequisiteId(), body.reason()), correlation.correlationId()));
    }

    private static <T> ResponseEntity<T> response(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
}
