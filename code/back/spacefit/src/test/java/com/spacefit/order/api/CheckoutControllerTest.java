package com.spacefit.order.api;

import com.spacefit.order.CheckoutCommand;
import com.spacefit.order.CheckoutOrderView;
import com.spacefit.order.FulfillmentType;
import com.spacefit.order.OrderCheckoutApi;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import com.spacefit.shared.CurrentCustomer;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CheckoutControllerTest {
    @Test
    void derivesCustomerAndActorFromSessionAndReturnsOrderLocation() {
        OrderCheckoutApi api = mock(OrderCheckoutApi.class);
        CurrentCustomer customer = mock(CurrentCustomer.class);
        CurrentActor actor = mock(CurrentActor.class);
        CorrelationContext correlation = mock(CorrelationContext.class);
        UUID customerId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        when(customer.findCustomerId()).thenReturn(Optional.of(customerId));
        when(actor.find()).thenReturn(Optional.of(new CurrentActorView(actorId, Set.of("ORDER_CREATE"))));
        when(correlation.correlationId()).thenReturn(UUID.randomUUID());
        when(api.checkout(any())).thenAnswer(invocation -> {
            CheckoutCommand command = invocation.getArgument(0);
            assertEquals(requestId, command.requestId());
            assertEquals(customerId, command.customerId());
            assertEquals(actorId, command.actorId());
            assertEquals(List.of(itemId), command.cartItemIds());
            return new CheckoutOrderView(orderId, "SF-00000001", customerId,
                    UUID.randomUUID(), UUID.randomUUID(), new BigDecimal("20.00"),
                    BigDecimal.ZERO, new BigDecimal("20.00"), FulfillmentType.PICKUP,
                    "PENDING_PAYMENT");
        });

        var result = new CheckoutController(api, customer, actor, correlation)
                .create(new CheckoutController.CheckoutRequest(requestId, 2,
                        List.of(itemId), FulfillmentType.PICKUP, null));

        assertEquals(201, result.getStatusCode().value());
        assertEquals("/api/v1/orders/" + orderId, result.getHeaders().getLocation().toString());
        assertEquals(orderId, result.getBody().orderId());
    }

    @Test
    void rejectsMissingOrDuplicateSelectionBeforeCallingCheckout() {
        OrderCheckoutApi api = mock(OrderCheckoutApi.class);
        CurrentCustomer customer = mock(CurrentCustomer.class);
        CurrentActor actor = mock(CurrentActor.class);
        when(customer.findCustomerId()).thenReturn(Optional.of(UUID.randomUUID()));
        when(actor.find()).thenReturn(Optional.of(new CurrentActorView(UUID.randomUUID(), Set.of())));
        CheckoutController controller = new CheckoutController(api, customer, actor,
                mock(CorrelationContext.class));
        UUID itemId = UUID.randomUUID();

        assertThrows(InvalidCheckoutRequestException.class, () -> controller.create(
                new CheckoutController.CheckoutRequest(UUID.randomUUID(), 1,
                        List.of(itemId, itemId), FulfillmentType.PICKUP, null)));
        verifyNoInteractions(api);
    }
}
