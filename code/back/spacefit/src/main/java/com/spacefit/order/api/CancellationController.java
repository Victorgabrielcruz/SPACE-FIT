package com.spacefit.order.api;

import com.spacefit.order.CancellationView;
import com.spacefit.order.application.CancellationService;
import com.spacefit.shared.CorrelationContext;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.JsonNode;
import java.util.UUID;

/** Foundation API: acceptance means a durable intention, never a cancellation decision. */
@RestController
@RequestMapping("/api/v1/orders/{orderId}/cancellation")
public class CancellationController {
    private final CancellationService service;
    private final CorrelationContext correlation;
    public CancellationController(CancellationService service,CorrelationContext correlation) {
        this.service=service; this.correlation=correlation;
    }
    @PostMapping @PreAuthorize("hasAuthority('ORDER_CANCEL_OWN')")
    public ResponseEntity<CancellationView> request(@PathVariable UUID orderId,
            @RequestBody(required=false) JsonNode body) {
        if(body!=null && (!body.isObject() || !body.isEmpty())) throw new InvalidCancellationRequestException();
        return ResponseEntity.accepted().cacheControl(CacheControl.noStore())
                .body(service.request(orderId,correlation.correlationId()));
    }
    @GetMapping @PreAuthorize("hasAuthority('ORDER_READ_OWN')")
    public ResponseEntity<CancellationView> get(@PathVariable UUID orderId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.get(orderId));
    }
}
