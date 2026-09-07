package com.spacefit.cart.api;

import com.spacefit.cart.application.model.CartView;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CartResponse(UUID id, List<CartItemResponse> items, BigDecimal subtotal,
		String currency, Instant updatedAt, long version) {

	public CartResponse {
		items = List.copyOf(items);
	}

	static CartResponse from(CartView view) {
		return new CartResponse(view.id(), view.items().stream().map(CartItemResponse::from).toList(),
				view.subtotal(), view.currency(), view.updatedAt(), view.version());
	}
}
