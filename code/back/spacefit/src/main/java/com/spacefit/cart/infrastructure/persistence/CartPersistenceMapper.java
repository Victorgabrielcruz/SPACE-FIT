package com.spacefit.cart.infrastructure.persistence;

import com.spacefit.cart.domain.cart.Cart;
import com.spacefit.cart.domain.cart.CartItem;
import com.spacefit.cart.domain.cart.CartQuantity;

/** Reconstrói agregados de domínio a partir das entidades JPA internas. */
final class CartPersistenceMapper {

	/** Impede instanciação de utilitário estático. */
	private CartPersistenceMapper() {
	}

	/**
	 * @param entity carrinho persistido
	 * @param maximumItemQuantity limite usado para revalidar quantidades
	 * @return agregado restaurado
	 */
	static Cart toDomain(CartEntity entity, int maximumItemQuantity) {
		return Cart.restore(entity.id(), entity.customerId(), entity.status(), entity.convertedOrderId(),
				entity.createdAt(), entity.updatedAt(), entity.version(), entity.items().stream()
						.map(item -> toDomain(item, maximumItemQuantity)).toList());
	}

	/** Converte e revalida uma entidade de item persistida. */
	private static CartItem toDomain(CartItemEntity entity, int maximumItemQuantity) {
		return CartItem.restore(entity.id(), entity.cartId(), entity.productVariantId(),
				CartQuantity.of(entity.quantity(), maximumItemQuantity), entity.createdAt(), entity.updatedAt());
	}
}
