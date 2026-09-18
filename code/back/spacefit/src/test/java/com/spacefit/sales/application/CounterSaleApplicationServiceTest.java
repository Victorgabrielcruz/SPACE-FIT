package com.spacefit.sales.application;

import com.spacefit.catalog.CatalogItemRequest;
import com.spacefit.catalog.CatalogSalesApi;
import com.spacefit.catalog.CatalogSalesItem;
import com.spacefit.payment.PaymentApi;
import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.PaymentView;
import com.spacefit.sales.CounterSaleCommand;
import com.spacefit.sales.application.port.CounterSaleStore;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CounterSaleApplicationServiceTest {
    @Test
    void rejectedPaymentNeverConsumesStockOrPersistsSale() {
        CounterSaleStore store = mock(CounterSaleStore.class);
        CatalogSalesApi catalog = mock(CatalogSalesApi.class);
        PaymentApi payment = mock(PaymentApi.class);
        CounterSaleCommand command = new CounterSaleCommand(UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), List.of(new CatalogItemRequest(UUID.randomUUID(), 2)));
        when(store.findByRequest(command.requestId())).thenReturn(Optional.empty());
        when(catalog.quoteForSale(command.items())).thenReturn(List.of(new CatalogSalesItem(
                UUID.randomUUID(), command.items().getFirst().productVariantId(),
                "Legging", "LEG-01", "Preto", "M", new BigDecimal("12.00"),
                new BigDecimal("5.00"), 10, true)));
        when(payment.createAndProcessCounterSale(any())).thenAnswer(invocation -> {
            var input = (com.spacefit.payment.CreateCounterSalePaymentCommand) invocation.getArgument(0);
            return new PaymentView(UUID.randomUUID(), PaymentReferenceType.COUNTER_SALE,
                    input.referenceId(), PaymentProviderType.FAKE, PaymentStatus.REJECTED,
                    input.amount(), "BRL", "DECLINED", Instant.now(), Instant.now(), 1);
        });

        assertThrows(IllegalStateException.class,
                () -> new CounterSaleApplicationService(store, catalog, payment).create(command));
        verify(catalog, never()).consumeCounterSale(any(), any(), any(), any());
        verify(store, never()).save(any());
    }
}
