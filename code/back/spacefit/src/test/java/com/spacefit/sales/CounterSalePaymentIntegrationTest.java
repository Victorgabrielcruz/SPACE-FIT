package com.spacefit.sales;

import com.spacefit.catalog.CatalogInventoryMovement;
import com.spacefit.catalog.CatalogItemRequest;
import com.spacefit.catalog.CatalogSalesItem;
import com.spacefit.catalog.application.CatalogModuleApi;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.application.port.PaymentEventPublisher;
import com.spacefit.payment.application.port.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"spring.docker.compose.enabled=false",
        "spacefit.messaging.dispatch-interval=1h"})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class CounterSalePaymentIntegrationTest {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
            .withDatabaseName("spacefit_counter_sale_test")
            .withUsername("spacefit")
            .withPassword("spacefit_test");

    @Autowired CounterSaleApi sales;
    @Autowired PaymentRepository payments;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean CatalogModuleApi catalog;
    @MockitoBean PaymentEventPublisher events;

    @Test
    void approvedFakePaymentAndSaleArePersistedOnceWithServerPrice() {
        CounterSaleCommand command = command();
        quoted(command);
        when(catalog.consumeCounterSale(any(), eq(command.items()), eq(command.actorId()),
                eq(command.correlationId()))).thenAnswer(invocation -> List.of(movement(
                        invocation.getArgument(0), command.items().getFirst().productVariantId())));

        CounterSaleView created = sales.create(command);
        assertEquals(created, sales.create(command));
        assertEquals("COMPLETED", created.status());
        assertEquals(new BigDecimal("24.00"), created.total());
        assertTrue(created.saleNumber().startsWith("VD-"));
        var payment = payments.findByReference(PaymentReferenceType.COUNTER_SALE,
                created.saleId()).orElseThrow();
        assertEquals(PaymentStatus.APPROVED, payment.status());
        assertEquals(created.paymentId(), payment.id());
        assertEquals(created.total(), payment.amount());
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from sales.counter_sale where id = ?", Integer.class, created.saleId()));
        assertEquals(new BigDecimal("24.00"), jdbc.queryForObject(
                "select line_total from sales.counter_sale_item where sale_id = ?",
                BigDecimal.class, created.saleId()));
        verify(catalog, times(1)).consumeCounterSale(any(), any(), any(), any());
        verify(catalog, times(1)).quoteForSale(any());
    }

    @Test
    void stockFailureRollsBackApprovedFakePaymentAndSale() {
        CounterSaleCommand command = command();
        Integer paymentsBefore = jdbc.queryForObject(
                "select count(*) from payment.payment where reference_type = 'COUNTER_SALE'",
                Integer.class);
        quoted(command);
        when(catalog.consumeCounterSale(any(), any(), any(), any()))
                .thenThrow(new IllegalStateException("stock unavailable"));

        assertThrows(IllegalStateException.class, () -> sales.create(command));
        assertEquals(0, jdbc.queryForObject(
                "select count(*) from sales.counter_sale where request_id = ?",
                Integer.class, command.requestId()));
        assertEquals(paymentsBefore, jdbc.queryForObject(
                "select count(*) from payment.payment where reference_type = 'COUNTER_SALE'",
                Integer.class));
    }

    @Test
    void requestIdCannotBeReusedWithDifferentItems() {
        CounterSaleCommand command = command();
        quoted(command);
        when(catalog.consumeCounterSale(any(), any(), any(), any()))
                .thenAnswer(invocation -> List.of(movement(
                        invocation.getArgument(0), command.items().getFirst().productVariantId())));
        sales.create(command);

        CounterSaleCommand changed = new CounterSaleCommand(command.requestId(), command.actorId(),
                command.correlationId(), List.of(new CatalogItemRequest(
                        command.items().getFirst().productVariantId(), 3)));
        assertThrows(IllegalStateException.class, () -> sales.create(changed));
        verify(catalog, times(1)).quoteForSale(any());
    }

    private void quoted(CounterSaleCommand command) {
        UUID variantId = command.items().getFirst().productVariantId();
        when(catalog.quoteForSale(command.items())).thenReturn(List.of(new CatalogSalesItem(
                UUID.randomUUID(), variantId, "Legging", "LEG-01", "Preto", "M",
                new BigDecimal("12.00"), new BigDecimal("5.00"), 10, true)));
    }

    private static CounterSaleCommand command() {
        return new CounterSaleCommand(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                List.of(new CatalogItemRequest(UUID.randomUUID(), 2)));
    }

    private static CatalogInventoryMovement movement(UUID saleId, UUID variantId) {
        return new CatalogInventoryMovement(UUID.randomUUID(), variantId,
                "COUNTER_SALE", 2, 10, 8, 0, 0, "COUNTER_SALE", saleId, Instant.now());
    }
}
