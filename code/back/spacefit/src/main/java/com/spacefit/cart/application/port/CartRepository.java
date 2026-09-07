package com.spacefit.cart.application.port;

import com.spacefit.cart.domain.cart.Cart;

import java.util.Optional;
import java.util.UUID;

public interface CartRepository {

	Optional<Cart> findActiveByCustomerId(UUID customerId);

	Optional<Cart> findActiveByCustomerIdForUpdate(UUID customerId);

	Optional<Cart> findByIdForUpdate(UUID cartId);

	Cart save(Cart cart);
}
