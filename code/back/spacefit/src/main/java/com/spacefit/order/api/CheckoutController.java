package com.spacefit.order.api;

import com.spacefit.order.CheckoutCommand;
import com.spacefit.order.CheckoutOrderView;
import com.spacefit.order.DeliveryPolicy;
import com.spacefit.order.FulfillmentType;
import com.spacefit.order.OrderCheckoutApi;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentCustomer;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/** HTTP entry point for creating a pending Order from the authenticated customer's cart. */
@RestController
@RequestMapping("/api/v1/checkout")
public class CheckoutController {
    private final OrderCheckoutApi checkout;
    private final CurrentCustomer customer;
    private final CurrentActor actor;
    private final CorrelationContext correlation;

    public CheckoutController(OrderCheckoutApi checkout, CurrentCustomer customer,
            CurrentActor actor, CorrelationContext correlation) {
        this.checkout = checkout;
        this.customer = customer;
        this.actor = actor;
        this.correlation = correlation;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ORDER_CREATE')")
    public ResponseEntity<CheckoutOrderView> create(@RequestBody CheckoutRequest request) {
        if (request == null) throw new InvalidCheckoutRequestException();
        UUID customerId = customer.findCustomerId().orElseThrow(UnauthenticatedOrderException::new);
        UUID actorId = actor.find().orElseThrow(UnauthenticatedOrderException::new).userId();
        CheckoutCommand command;
        try {
            command = new CheckoutCommand(request.requestId(), customerId,
                    request.cartVersion(), request.cartItemIds(), request.fulfillmentType(),
                    request.addressId(), actorId, correlation.correlationId(),
                    Boolean.TRUE.equals(request.deliveryAccepted()), request.deliveryPolicyVersion());
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new InvalidCheckoutRequestException();
        }
        CheckoutOrderView order = checkout.checkout(command);
        return ResponseEntity.created(URI.create("/api/v1/orders/" + order.orderId()))
                .cacheControl(CacheControl.noStore()).body(order);
    }

    @GetMapping("/delivery-policy")
    @PreAuthorize("hasAuthority('ORDER_CREATE')")
    public ResponseEntity<DeliveryPolicy.View> deliveryPolicy() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(DeliveryPolicy.current());
    }

    public record CheckoutRequest(UUID requestId, long cartVersion, List<UUID> cartItemIds,
            FulfillmentType fulfillmentType, UUID addressId, Boolean deliveryAccepted, String deliveryPolicyVersion) {
        public CheckoutRequest(UUID requestId, long cartVersion, List<UUID> cartItemIds,
                FulfillmentType fulfillmentType, UUID addressId) {
            this(requestId, cartVersion, cartItemIds, fulfillmentType, addressId, false, null);
        }
    }
}
