package com.spacefit.sales.application;

import com.spacefit.catalog.CatalogInventoryMovement;
import com.spacefit.catalog.CatalogItemRequest;
import com.spacefit.catalog.CatalogSalesApi;
import com.spacefit.catalog.CatalogSalesItem;
import com.spacefit.payment.CreateCounterSalePaymentCommand;
import com.spacefit.payment.PaymentApi;
import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.sales.CounterSaleApi;
import com.spacefit.sales.CounterSaleCommand;
import com.spacefit.sales.CounterSaleView;
import com.spacefit.sales.application.port.CounterSaleStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The Fake payment, stock consumption and sale record commit or roll back together. */
@Service
public class CounterSaleApplicationService implements CounterSaleApi {
    private final CounterSaleStore sales;
    private final CatalogSalesApi catalog;
    private final PaymentApi payments;

    public CounterSaleApplicationService(CounterSaleStore sales, CatalogSalesApi catalog,
            PaymentApi payments) {
        this.sales = sales;
        this.catalog = catalog;
        this.payments = payments;
    }

    @Override
    @Transactional
    public CounterSaleView create(CounterSaleCommand command) {
        if (command == null) throw new IllegalArgumentException("Sale command is required");
        String fingerprint = fingerprint(command);
        sales.lockRequest(command.requestId());
        var existing = sales.findByRequest(command.requestId());
        if (existing.isPresent()) {
            if (!existing.get().fingerprint().equals(fingerprint)) {
                throw new IllegalStateException("Sale request id was reused with different input");
            }
            return existing.get().view();
        }

        Map<UUID, CatalogSalesItem> quotes = quote(command.items());
        List<CounterSaleStore.Item> items = command.items().stream().map(request -> {
            CatalogSalesItem quoted = quotes.get(request.productVariantId());
            return new CounterSaleStore.Item(quoted.productVariantId(), quoted.productId(),
                    quoted.productName(), quoted.sku(), quoted.color(), quoted.size(),
                    request.quantity(), quoted.unitPrice(), quoted.unitCost(),
                    quoted.unitPrice().multiply(BigDecimal.valueOf(request.quantity())).setScale(2));
        }).toList();
        BigDecimal total = items.stream().map(CounterSaleStore.Item::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2);
        if (total.signum() <= 0) throw new IllegalStateException("Sale total must be positive");

        UUID saleId = UUID.randomUUID();
        var payment = payments.createAndProcessCounterSale(
                new CreateCounterSalePaymentCommand(saleId, total, command.correlationId()));
        if (payment == null || payment.paymentId() == null
                || payment.status() != PaymentStatus.APPROVED
                || payment.provider() != PaymentProviderType.FAKE
                || payment.referenceType() != PaymentReferenceType.COUNTER_SALE
                || !saleId.equals(payment.referenceId())
                || payment.amount().compareTo(total) != 0 || !"BRL".equals(payment.currency())) {
            throw new IllegalStateException("Counter sale payment was not approved");
        }

        List<CatalogInventoryMovement> movements = catalog.consumeCounterSale(saleId,
                command.items(), command.actorId(), command.correlationId());
        Map<UUID, Long> expectedMovements = new HashMap<>();
        command.items().forEach(item -> expectedMovements.put(item.productVariantId(), item.quantity()));
        Map<UUID, Long> actualMovements = new HashMap<>();
        if (movements == null || movements.size() != items.size()
                || movements.stream().anyMatch(movement -> movement == null
                    || movement.movementId() == null
                    || !"COUNTER_SALE".equals(movement.type())
                    || !saleId.equals(movement.referenceId())
                    || !"COUNTER_SALE".equals(movement.referenceType())
                    || actualMovements.putIfAbsent(movement.productVariantId(),
                            movement.quantity()) != null)
                || !expectedMovements.equals(actualMovements)) {
            throw new IllegalStateException("Counter sale stock consumption was not confirmed");
        }

        String number = sales.nextSaleNumber();
        sales.save(new CounterSaleStore.NewSale(saleId, command.requestId(), fingerprint,
                number, command.actorId(), payment.paymentId(), total, total, items));
        return new CounterSaleView(saleId, number, payment.paymentId(), command.actorId(),
                total, total, "COMPLETED");
    }

    private Map<UUID, CatalogSalesItem> quote(List<CatalogItemRequest> requests) {
        List<CatalogSalesItem> response = catalog.quoteForSale(requests);
        if (response == null || response.size() != requests.size()) {
            throw new IllegalStateException("Catalog sale quote is incomplete");
        }
        Map<UUID, Long> quantities = new HashMap<>();
        requests.forEach(item -> quantities.put(item.productVariantId(), item.quantity()));
        Map<UUID, CatalogSalesItem> result = new HashMap<>();
        for (CatalogSalesItem item : response) {
            if (item == null || item.productId() == null || item.productVariantId() == null
                    || item.productName() == null || item.productName().isBlank()
                    || item.sku() == null || item.sku().isBlank()
                    || item.unitPrice() == null || item.unitPrice().signum() < 0
                    || item.unitCost() == null || item.unitCost().signum() < 0
                    || item.unitPrice().scale() > 2 || item.unitCost().scale() > 2
                    || !item.sellable() || !quantities.containsKey(item.productVariantId())
                    || item.availableQuantity() < quantities.get(item.productVariantId())
                    || result.putIfAbsent(item.productVariantId(), item) != null) {
                throw new IllegalStateException("Catalog sale quote is invalid or unavailable");
            }
        }
        return result;
    }

    private static String fingerprint(CounterSaleCommand command) {
        String raw = command.actorId() + ":" + command.items().stream()
                .sorted((a, b) -> a.productVariantId().compareTo(b.productVariantId()))
                .map(item -> item.productVariantId() + ":" + item.quantity())
                .reduce((a, b) -> a + "," + b).orElseThrow();
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
