package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.DomainValidationException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Entidade que associa uma variante de produto e sua quantidade a um carrinho.
 *
 * <p>Preço e dados de apresentação não pertencem a esta entidade: eles são
 * consultados no Catalog para que a resposta sempre use informações atuais.</p>
 */
public final class CartItem {

	private final UUID id;
	private final UUID cartId;
	private final UUID productVariantId;
	private CartQuantity quantity;
	private final Instant createdAt;
	private Instant updatedAt;

	/**
	 * Constrói a entidade e valida identidade, quantidade e ordem temporal.
	 */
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

	/**
	 * Cria um item novo com datas de criação e atualização iguais.
	 *
	 * @param id identificador do item
	 * @param cartId identificador do carrinho proprietário
	 * @param productVariantId variante selecionada
	 * @param quantity quantidade inicial
	 * @param now instante da criação
	 * @return item criado
	 */
	public static CartItem create(UUID id, UUID cartId, UUID productVariantId,
			CartQuantity quantity, Instant now) {
		return new CartItem(id, cartId, productVariantId, quantity, now, now);
	}

	/**
	 * Reconstitui um item previamente persistido, reaplicando suas invariantes.
	 *
	 * @param id identificador do item
	 * @param cartId identificador do carrinho proprietário
	 * @param productVariantId variante selecionada
	 * @param quantity quantidade persistida
	 * @param createdAt instante de criação
	 * @param updatedAt instante da última atualização
	 * @return item restaurado
	 */
	public static CartItem restore(UUID id, UUID cartId, UUID productVariantId,
			CartQuantity quantity, Instant createdAt, Instant updatedAt) {
		return new CartItem(id, cartId, productVariantId, quantity, createdAt, updatedAt);
	}

	/**
	 * Acrescenta uma quantidade à quantidade atual.
	 *
	 * @param increment quantidade a acrescentar
	 * @param now instante da alteração
	 */
	void increment(CartQuantity increment, Instant now) {
		CartQuantity changed = quantity.plus(increment);
		changeQuantity(changed, now);
	}

	/**
	 * Substitui a quantidade quando o novo valor difere do atual.
	 *
	 * @param quantity nova quantidade
	 * @param now instante da alteração
	 */
	void changeQuantity(CartQuantity quantity, Instant now) {
		CartQuantity changed = Objects.requireNonNull(quantity, "Cart item quantity is required");
		if (!this.quantity.equals(changed)) {
			requireMutationTime(now);
			this.quantity = changed;
			updatedAt = now;
		}
	}

	/** Valida que uma mutação não faça o relógio da entidade retroceder. */
	private void requireMutationTime(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Cart item update timestamp cannot move backwards");
		}
	}

	/** @return identificador do item */
	public UUID id() { return id; }
	/** @return identificador do carrinho proprietário */
	public UUID cartId() { return cartId; }
	/** @return identificador da variante de produto */
	public UUID productVariantId() { return productVariantId; }
	/** @return quantidade validada */
	public CartQuantity quantity() { return quantity; }
	/** @return instante de criação */
	public Instant createdAt() { return createdAt; }
	/** @return instante da última alteração */
	public Instant updatedAt() { return updatedAt; }
}
