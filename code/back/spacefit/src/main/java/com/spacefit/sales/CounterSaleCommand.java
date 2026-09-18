package com.spacefit.sales;

import com.spacefit.catalog.CatalogItemRequest;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Trusted POS input. Prices and provider are resolved on the server. */
public record CounterSaleCommand(UUID requestId, UUID actorId, UUID correlationId,
        List<CatalogItemRequest> items) {
    public CounterSaleCommand {
        Objects.requireNonNull(requestId, "Sale request id is required");
        Objects.requireNonNull(actorId, "Sale actor id is required");
        Objects.requireNonNull(correlationId, "Sale correlation id is required");
        Objects.requireNonNull(items, "Sale items are required");
        items = List.copyOf(items);
        if (items.isEmpty() || items.stream().map(CatalogItemRequest::productVariantId)
                .distinct().count() != items.size()) {
            throw new IllegalArgumentException("Sale must contain distinct items");
        }
    }
}
