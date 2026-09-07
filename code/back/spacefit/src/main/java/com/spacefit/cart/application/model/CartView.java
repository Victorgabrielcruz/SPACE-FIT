package com.spacefit.cart.application.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CartView(UUID id, List<CartItemView> items, BigDecimal subtotal,
		String currency, Instant updatedAt, long version) {

	public CartView {
		items = List.copyOf(items);
	}
}
