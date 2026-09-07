package com.spacefit.cart.infrastructure.persistence;

import com.spacefit.cart.domain.cart.Cart;
import com.spacefit.cart.domain.cart.CartItem;
import com.spacefit.cart.domain.cart.CartStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.BatchSize;

import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Entity
@Table(name = "cart", schema = "cart")
class CartEntity {

	@Id
	private UUID id;

	@Column(name = "customer_id", nullable = false, updatable = false)
	private UUID customerId;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 16)
	private CartStatus status;

	@Column(name = "converted_order_id")
	private UUID convertedOrderId;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	@Column(name = "version", nullable = false)
	private long version;

	@OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
	@BatchSize(size = 50)
	private Set<CartItemEntity> items = new LinkedHashSet<>();

	protected CartEntity() {
	}

	CartEntity(Cart cart) {
		id = cart.id();
		customerId = cart.customerId();
		version = cart.version();
		apply(cart);
	}

	void apply(Cart cart) {
		if (!id.equals(cart.id()) || !customerId.equals(cart.customerId())) {
			throw new IllegalArgumentException("Cart identity and ownership cannot be changed");
		}
		status = cart.status();
		convertedOrderId = cart.convertedOrderId();
		createdAt = cart.createdAt();
		updatedAt = cart.updatedAt();
		syncItems(cart.items());
	}

	private void syncItems(java.util.List<CartItem> source) {
		var existing = items.stream().collect(Collectors.toMap(CartItemEntity::id, Function.identity()));
		var sourceIds = source.stream().map(CartItem::id).collect(Collectors.toCollection(HashSet::new));
		items.removeIf(entity -> !sourceIds.contains(entity.id()));
		source.forEach(item -> {
			CartItemEntity entity = existing.get(item.id());
			if (entity == null) {
				items.add(new CartItemEntity(this, item));
			} else {
				entity.apply(item);
			}
		});
	}

	UUID id() { return id; }
	UUID customerId() { return customerId; }
	CartStatus status() { return status; }
	UUID convertedOrderId() { return convertedOrderId; }
	Instant createdAt() { return createdAt; }
	Instant updatedAt() { return updatedAt; }
	long version() { return version; }
	java.util.List<CartItemEntity> items() {
		return items.stream().sorted(java.util.Comparator.comparing(CartItemEntity::createdAt)
				.thenComparing(CartItemEntity::id)).toList();
	}
}
