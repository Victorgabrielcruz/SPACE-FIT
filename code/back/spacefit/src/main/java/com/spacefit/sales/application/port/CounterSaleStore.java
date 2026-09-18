package com.spacefit.sales.application.port;

import com.spacefit.sales.CounterSaleView;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CounterSaleStore {
    void lockRequest(UUID requestId);
    Optional<StoredSale> findByRequest(UUID requestId);
    String nextSaleNumber();
    void save(NewSale sale);

    record Item(UUID variantId, UUID productId, String productName, String sku,
            String color, String size, long quantity, BigDecimal unitPrice,
            BigDecimal unitCost, BigDecimal lineTotal) { }
    record NewSale(UUID saleId, UUID requestId, String fingerprint, String saleNumber,
            UUID actorId, UUID paymentId, BigDecimal subtotal, BigDecimal total,
            List<Item> items) { }
    record StoredSale(CounterSaleView view, String fingerprint) { }
}
