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

/** Adaptador JPA que implementa a porta de persistência e traduz conflitos técnicos. */
@Repository
class CartRepositoryAdapter implements CartRepository {

	private final SpringDataCartRepository carts;
	private final int maximumItemQuantity;

	/**
	 * @param carts repositório Spring Data
	 * @param maximumItemQuantity limite usado ao restaurar quantidades
	 */
	CartRepositoryAdapter(SpringDataCartRepository carts,
			@Value("${spacefit.cart.maximum-item-quantity:99}") int maximumItemQuantity) {
		this.carts = carts;
		if (maximumItemQuantity <= 0) {
			throw new IllegalArgumentException("Maximum cart item quantity must be positive");
		}
		this.maximumItemQuantity = maximumItemQuantity;
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(readOnly = true)
	public Optional<Cart> findActiveByCustomerId(UUID customerId) {
		return carts.findByCustomerIdAndStatus(customerId, CartStatus.ACTIVE).map(this::toDomain);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional
	public Optional<Cart> findActiveByCustomerIdForUpdate(UUID customerId) {
		return carts.findByCustomerIdAndStatusForUpdate(customerId, CartStatus.ACTIVE).map(this::toDomain);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional
	public Optional<Cart> findActiveByCustomerIdAndItemIdForUpdate(UUID customerId, UUID itemId) {
		return carts.findByCustomerIdAndStatusAndItemIdForUpdate(customerId, CartStatus.ACTIVE, itemId)
				.map(this::toDomain);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional
	public Optional<Cart> findByIdAndCustomerIdForUpdate(UUID cartId, UUID customerId) {
		return carts.findByIdAndCustomerIdForUpdate(cartId, customerId).map(this::toDomain);
	}

	/** {@inheritDoc} */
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

	/** {@inheritDoc} */
	@Override
	@Transactional
	public void saveConversion(Cart convertedCart, Cart successorCart) {
		try {
			CartEntity converted = carts.findById(convertedCart.id())
					.orElseThrow(() -> new IllegalStateException("Locked cart disappeared during conversion"));
			if (converted.version() != convertedCart.version()) {
				throw new OptimisticLockingFailureException(
						"Cart was concurrently modified: " + convertedCart.id());
			}
			converted.apply(convertedCart);
			carts.saveAndFlush(converted);
			if (successorCart != null) {
				carts.saveAndFlush(new CartEntity(successorCart));
			}
		} catch (OptimisticLockingFailureException failure) {
			throw new CartConcurrentUpdateException(convertedCart.id(), failure);
		} catch (DataIntegrityViolationException failure) {
			throw CartConstraintTranslator.translate(convertedCart.id(), failure);
		}
	}

	/** Reconstitui o agregado usando o limite de quantidade configurado. */
	private Cart toDomain(CartEntity entity) {
		return CartPersistenceMapper.toDomain(entity, maximumItemQuantity);
	}
}
