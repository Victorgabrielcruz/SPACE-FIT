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

/** Entidade JPA de um item pertencente à raiz persistente do carrinho. */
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

	/** Construtor exigido pelo provedor JPA. */
	protected CartItemEntity() {
	}

	/**
	 * @param cart entidade pai
	 * @param item item de domínio a persistir
	 */
	CartItemEntity(CartEntity cart, CartItem item) {
		this.id = item.id();
		this.cart = cart;
		this.productVariantId = item.productVariantId();
		apply(item);
	}

	/** Atualiza quantidade e datas sem permitir troca de identidade, pai ou variante. */
	void apply(CartItem item) {
		if (!id.equals(item.id()) || !cart.id().equals(item.cartId())
				|| !productVariantId.equals(item.productVariantId())) {
			throw new IllegalArgumentException("Cart item identity and ownership cannot be changed");
		}
		quantity = item.quantity().value();
		createdAt = item.createdAt();
		updatedAt = item.updatedAt();
	}

	/** @return identificador persistido */
	UUID id() { return id; }
	/** @return identificador do carrinho pai */
	UUID cartId() { return cart.id(); }
	/** @return variante persistida */
	UUID productVariantId() { return productVariantId; }
	/** @return quantidade persistida */
	int quantity() { return quantity; }
	/** @return instante de criação */
	Instant createdAt() { return createdAt; }
	/** @return instante da última alteração */
	Instant updatedAt() { return updatedAt; }

	/** Compara entidades pela identidade persistente. */
	@Override
	public boolean equals(Object other) {
		return this == other || other instanceof CartItemEntity that && Objects.equals(id, that.id);
	}

	/** @return código derivado exclusivamente da identidade persistente */
	@Override
	public int hashCode() {
		return Objects.hashCode(id);
	}
}
