package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.DomainValidationException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class CartItem {

	private final UUID id;
	private final UUID cartId;
	private final UUID productVariantId;
	private CartQuantity quantity;
	private final Instant createdAt;
	private Instant updatedAt;

	private CartItem(UUID id, UUID cartId, UUID productVariantId, CartQuantity quantity,
			Instant createdAt, Instant updatedAt) {
		this.id = Objects.requireNonNull(id, "Cart item id is required");
		this.cartId = Objects.requireNonNull(cartId, "Cart item cart id is required");
		this.productVariantId = Objects.requireNonNull(productVariantId, "Cart item variant id is required");
		this.quantity = Objects.requireNonNull(quantity, "Cart item quantity is required");
		this.createdAt = Objects.requireNonNull(createdAt, "Cart item creation timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Cart item update timestamp is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Cart item update timestamp cannot precede creation");
		}
	}

	public static CartItem create(UUID id, UUID cartId, UUID productVariantId,
			CartQuantity quantity, Instant now) {
		return new CartItem(id, cartId, productVariantId, quantity, now, now);
	}

	public static CartItem restore(UUID id, UUID cartId, UUID productVariantId,
			CartQuantity quantity, Instant createdAt, Instant updatedAt) {
		return new CartItem(id, cartId, productVariantId, quantity, createdAt, updatedAt);
	}

	void increment(CartQuantity increment, Instant now) {
		CartQuantity changed = quantity.plus(increment);
		changeQuantity(changed, now);
	}

	void changeQuantity(CartQuantity quantity, Instant now) {
		CartQuantity changed = Objects.requireNonNull(quantity, "Cart item quantity is required");
		if (!this.quantity.equals(changed)) {
			requireMutationTime(now);
			this.quantity = changed;
			updatedAt = now;
		}
	}

	private void requireMutationTime(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Cart item update timestamp cannot move backwards");
		}
	}

	public UUID id() { return id; }
	public UUID cartId() { return cartId; }
	public UUID productVariantId() { return productVariantId; }
	public CartQuantity quantity() { return quantity; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
}
