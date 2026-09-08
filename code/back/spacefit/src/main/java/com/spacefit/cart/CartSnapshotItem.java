package com.spacefit.cart;

import java.util.Objects;
import java.util.UUID;

public record CartSnapshotItem(UUID cartItemId, UUID productVariantId, int quantity) {

	public CartSnapshotItem {
		Objects.requireNonNull(cartItemId, "Cart snapshot item id is required");
		Objects.requireNonNull(productVariantId, "Cart snapshot variant id is required");
		if (quantity <= 0) {
			throw new IllegalArgumentException("Cart snapshot quantity must be positive");
		}
	}
}
