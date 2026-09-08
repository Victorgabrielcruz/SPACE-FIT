package com.spacefit.cart;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Immutable cart state used by checkout without exposing the aggregate. */
public record CartSnapshot(UUID cartId, long version, UUID customerId, List<CartSnapshotItem> items) {

	public CartSnapshot {
		Objects.requireNonNull(cartId, "Cart snapshot id is required");
		Objects.requireNonNull(customerId, "Cart snapshot customer id is required");
		if (version < 0) {
			throw new IllegalArgumentException("Cart snapshot version cannot be negative");
		}
		items = List.copyOf(Objects.requireNonNull(items, "Cart snapshot items are required"));
		if (items.isEmpty()) {
			throw new IllegalArgumentException("Cart snapshot requires selected items");
		}
	}
}
