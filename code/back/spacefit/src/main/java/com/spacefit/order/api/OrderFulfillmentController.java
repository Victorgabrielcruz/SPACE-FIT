package com.spacefit.order.api;

import com.spacefit.order.OrderFulfillmentView;
import com.spacefit.order.application.OrderFulfillmentService;
import com.spacefit.shared.CorrelationContext;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/orders")
public class OrderFulfillmentController {
    private final OrderFulfillmentService service;
    private final CorrelationContext correlation;
    public OrderFulfillmentController(OrderFulfillmentService service, CorrelationContext correlation) {
        this.service = service; this.correlation = correlation;
    }

    @PostMapping("/{orderId}/shipment")
    @PreAuthorize("hasAuthority('ORDER_UPDATE_STATUS')")
    public ResponseEntity<OrderFulfillmentView> ship(@PathVariable UUID orderId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(service.ship(orderId, correlation.correlationId()));
    }

    @PostMapping("/{orderId}/delivery")
    @PreAuthorize("hasAuthority('ORDER_UPDATE_STATUS')")
    public ResponseEntity<OrderFulfillmentView> deliver(@PathVariable UUID orderId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(service.deliver(orderId, correlation.correlationId()));
    }
}
