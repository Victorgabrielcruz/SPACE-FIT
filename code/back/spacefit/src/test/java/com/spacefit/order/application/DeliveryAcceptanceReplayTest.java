package com.spacefit.order.application;

import com.spacefit.order.*;
import com.spacefit.order.application.port.CheckoutOrderStore;
import com.spacefit.cart.CartCheckoutApi;
import com.spacefit.catalog.CatalogInventoryApi;
import com.spacefit.customer.CustomerQueryApi;
import com.spacefit.payment.PaymentApi;
import com.spacefit.shared.AuditApi;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeliveryAcceptanceReplayTest {
    @Test void committedEarlierPolicyReplaysWithoutRevalidationOrNewAudit() throws Exception {
        replay("previous-policy-version", true,
                new DeliveryAcceptanceView(DeliveryPolicy.ID, "previous-policy-version", "Earlier notice", true,
                        Instant.parse("2026-09-01T12:00:00Z")));
    }
    @Test void historicalRequestWithoutAcceptanceReplaysWithoutInventingIt() throws Exception {
        replay(null, false, null);
    }
    private void replay(String version, boolean accepted, DeliveryAcceptanceView snapshot) throws Exception {
        var store = mock(CheckoutOrderStore.class);
        var customers = mock(CustomerQueryApi.class);
        var carts = mock(CartCheckoutApi.class);
        var catalog = mock(CatalogInventoryApi.class);
        var payments = mock(PaymentApi.class);
        var audit = mock(AuditApi.class);
        var command = new CheckoutCommand(UUID.randomUUID(), UUID.randomUUID(), 1, List.of(UUID.randomUUID()),
                FulfillmentType.DELIVERY, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), accepted, version);
        String raw = "1:DELIVERY:" + command.addressId() + ":" + command.cartItemIds().getFirst();
        if (accepted || version != null) raw += ":acceptance:" + accepted + ":" + version;
        String fingerprint = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));
        var prior = new CheckoutOrderView(UUID.randomUUID(), "SF-1", command.customerId(), UUID.randomUUID(), UUID.randomUUID(),
                BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.TEN, FulfillmentType.DELIVERY, "IN_PREPARATION",
                Instant.parse("2026-09-02T12:00:00Z"), null, null, snapshot);
        when(store.findByRequest(command.customerId(), command.requestId()))
                .thenReturn(Optional.of(new CheckoutOrderStore.StoredCheckout(prior, fingerprint)));
        var service = new OrderCheckoutApplicationService(store, customers, carts, catalog, payments, audit, Clock.systemUTC());
        assertSame(prior, service.checkout(command));
        verifyNoInteractions(customers, carts, catalog, payments, audit);
        verify(store, never()).save(any());
    }
}
