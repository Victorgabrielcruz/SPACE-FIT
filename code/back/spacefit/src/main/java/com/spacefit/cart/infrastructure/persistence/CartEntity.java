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

/** Entidade JPA que persiste a raiz do agregado e sincroniza seus itens filhos. */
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

	/** Construtor exigido pelo provedor JPA. */
	protected CartEntity() {
	}

	/** @param cart agregado novo a converter em entidade */
	CartEntity(Cart cart) {
		id = cart.id();
		customerId = cart.customerId();
		version = cart.version();
		apply(cart);
	}

	/**
	 * Atualiza campos mutáveis sem permitir troca de identidade ou proprietário.
	 *
	 * @param cart estado de domínio a aplicar
	 */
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

	/** Cria, atualiza e remove entidades filhas para espelhar exatamente o agregado. */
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

	/** @return identificador persistido */
	UUID id() { return id; }
	/** @return proprietário persistido */
	UUID customerId() { return customerId; }
	/** @return estado persistido */
	CartStatus status() { return status; }
	/** @return pedido convertido ou {@code null} */
	UUID convertedOrderId() { return convertedOrderId; }
	/** @return instante de criação */
	Instant createdAt() { return createdAt; }
	/** @return instante da última alteração */
	Instant updatedAt() { return updatedAt; }
	/** @return versão otimista gerenciada pelo JPA */
	long version() { return version; }
	/** @return itens ordenados por criação e identificador para restauração determinística */
	java.util.List<CartItemEntity> items() {
		return items.stream().sorted(java.util.Comparator.comparing(CartItemEntity::createdAt)
				.thenComparing(CartItemEntity::id)).toList();
	}
}
