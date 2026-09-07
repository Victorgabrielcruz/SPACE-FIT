package com.spacefit.cart.infrastructure.persistence;

import com.spacefit.cart.application.CartConcurrentUpdateException;
import com.spacefit.cart.application.port.CartRepository;
import com.spacefit.cart.domain.cart.Cart;
import com.spacefit.cart.domain.cart.CartStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Repository
class CartRepositoryAdapter implements CartRepository {

	private final SpringDataCartRepository carts;
	private final int maximumItemQuantity;

	CartRepositoryAdapter(SpringDataCartRepository carts,
			@Value("${spacefit.cart.maximum-item-quantity:99}") int maximumItemQuantity) {
		this.carts = carts;
		if (maximumItemQuantity <= 0) {
			throw new IllegalArgumentException("Maximum cart item quantity must be positive");
		}
		this.maximumItemQuantity = maximumItemQuantity;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Cart> findActiveByCustomerId(UUID customerId) {
		return carts.findByCustomerIdAndStatus(customerId, CartStatus.ACTIVE).map(this::toDomain);
	}

	@Override
	@Transactional
	public Optional<Cart> findActiveByCustomerIdForUpdate(UUID customerId) {
		return carts.findByCustomerIdAndStatusForUpdate(customerId, CartStatus.ACTIVE).map(this::toDomain);
	}

	@Override
	@Transactional
	public Optional<Cart> findActiveByCustomerIdAndItemIdForUpdate(UUID customerId, UUID itemId) {
		return carts.findByCustomerIdAndStatusAndItemIdForUpdate(customerId, CartStatus.ACTIVE, itemId)
				.map(this::toDomain);
	}

	@Override
	@Transactional
	public Optional<Cart> findByIdForUpdate(UUID cartId) {
		return carts.findByIdForUpdate(cartId).map(this::toDomain);
	}

	@Override
	@Transactional
	public Cart save(Cart cart) {
		try {
			CartEntity entity = carts.findById(cart.id()).map(existing -> {
				if (existing.version() != cart.version()) {
					throw new OptimisticLockingFailureException(
							"Cart was concurrently modified: " + cart.id());
				}
				existing.apply(cart);
				return existing;
			}).orElseGet(() -> new CartEntity(cart));
			return toDomain(carts.saveAndFlush(entity));
		} catch (OptimisticLockingFailureException failure) {
			throw new CartConcurrentUpdateException(cart.id(), failure);
		} catch (DataIntegrityViolationException failure) {
			throw CartConstraintTranslator.translate(cart.id(), failure);
		}
	}

	private Cart toDomain(CartEntity entity) {
		return CartPersistenceMapper.toDomain(entity, maximumItemQuantity);
	}
}
