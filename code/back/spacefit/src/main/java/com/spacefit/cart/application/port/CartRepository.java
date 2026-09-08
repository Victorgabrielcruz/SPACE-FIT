package com.spacefit.cart.application.port;

import com.spacefit.cart.domain.cart.Cart;

import java.util.Optional;
import java.util.UUID;

public interface CartRepository {

	Optional<Cart> findActiveByCustomerId(UUID customerId);

	Optional<Cart> findActiveByCustomerIdForUpdate(UUID customerId);

	Optional<Cart> findActiveByCustomerIdAndItemIdForUpdate(UUID customerId, UUID itemId);

	Optional<Cart> findByIdAndCustomerIdForUpdate(UUID cartId, UUID customerId);

	Cart save(Cart cart);

	void saveConversion(Cart convertedCart, Cart successorCart);
}
