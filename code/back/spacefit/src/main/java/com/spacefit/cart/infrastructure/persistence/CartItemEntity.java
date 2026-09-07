package com.spacefit.cart.infrastructure.persistence;

import com.spacefit.cart.domain.cart.CartItem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "cart_item", schema = "cart")
class CartItemEntity {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "cart_id", nullable = false, updatable = false)
	private CartEntity cart;

	@Column(name = "product_variant_id", nullable = false, updatable = false)
	private UUID productVariantId;

	@Column(name = "quantity", nullable = false)
	private int quantity;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected CartItemEntity() {
	}

	CartItemEntity(CartEntity cart, CartItem item) {
		this.id = item.id();
		this.cart = cart;
		this.productVariantId = item.productVariantId();
		apply(item);
	}

	void apply(CartItem item) {
		if (!id.equals(item.id()) || !cart.id().equals(item.cartId())
				|| !productVariantId.equals(item.productVariantId())) {
			throw new IllegalArgumentException("Cart item identity and ownership cannot be changed");
		}
		quantity = item.quantity().value();
		createdAt = item.createdAt();
		updatedAt = item.updatedAt();
	}

	UUID id() { return id; }
	UUID cartId() { return cart.id(); }
	UUID productVariantId() { return productVariantId; }
	int quantity() { return quantity; }
	Instant createdAt() { return createdAt; }
	Instant updatedAt() { return updatedAt; }

	@Override
	public boolean equals(Object other) {
		return this == other || other instanceof CartItemEntity that && Objects.equals(id, that.id);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(id);
	}
}
