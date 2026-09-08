package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.DomainValidationException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class Cart {

	private final UUID id;
	private final UUID customerId;
	private CartStatus status;
	private UUID convertedOrderId;
	private final Instant createdAt;
	private Instant updatedAt;
	private long version;
	private final List<CartItem> items;

	private Cart(UUID id, UUID customerId, CartStatus status, UUID convertedOrderId,
			Instant createdAt, Instant updatedAt, long version, List<CartItem> items) {
		this.id = Objects.requireNonNull(id, "Cart id is required");
		this.customerId = Objects.requireNonNull(customerId, "Cart customer id is required");
		this.status = Objects.requireNonNull(status, "Cart status is required");
		this.convertedOrderId = convertedOrderId;
		this.createdAt = Objects.requireNonNull(createdAt, "Cart creation timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Cart update timestamp is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Cart update timestamp cannot precede creation");
		}
		if (version < 0) {
			throw new DomainValidationException("Cart version cannot be negative");
		}
		validateConversionState();
		this.version = version;
		this.items = validateItems(items);
	}

	public static Cart create(UUID id, UUID customerId, Instant now) {
		return new Cart(id, customerId, CartStatus.ACTIVE, null, now, now, 0, List.of());
	}

	public static Cart restore(UUID id, UUID customerId, CartStatus status, UUID convertedOrderId,
			Instant createdAt, Instant updatedAt, long version, List<CartItem> items) {
		return new Cart(id, customerId, status, convertedOrderId, createdAt, updatedAt, version, items);
	}

	public CartItem addItem(UUID itemId, UUID productVariantId, CartQuantity quantity, Instant now) {
		requireActive();
		Objects.requireNonNull(itemId, "Cart item id is required");
		Objects.requireNonNull(productVariantId, "Cart item variant id is required");
		Objects.requireNonNull(quantity, "Cart item quantity is required");
		requireMutationTime(now);

		CartItem existing = itemByVariant(productVariantId);
		if (existing != null) {
			existing.increment(quantity, now);
			touch(now);
			return existing;
		}
		if (items.stream().anyMatch(item -> item.id().equals(itemId))) {
			throw new DomainValidationException("Cart item id is already registered");
		}
		CartItem item = CartItem.create(itemId, id, productVariantId, quantity, now);
		items.add(item);
		touch(now);
		return item;
	}

	public CartItem changeQuantity(UUID itemId, CartQuantity quantity, Instant now) {
		requireActive();
		CartItem item = item(itemId);
		Objects.requireNonNull(quantity, "Cart item quantity is required");
		if (!item.quantity().equals(quantity)) {
			requireMutationTime(now);
			item.changeQuantity(quantity, now);
			touch(now);
		}
		return item;
	}

	public CartItem removeItem(UUID itemId, Instant now) {
		requireActive();
		CartItem removed = item(itemId);
		requireMutationTime(now);
		items.remove(removed);
		touch(now);
		return removed;
	}

	public void clear(Instant now) {
		requireActive();
		if (!items.isEmpty()) {
			requireMutationTime(now);
			items.clear();
			touch(now);
		}
	}

	public boolean convert(UUID orderId, Instant now) {
		Objects.requireNonNull(orderId, "Converted order id is required");
		if (status == CartStatus.CONVERTED) {
			if (orderId.equals(convertedOrderId)) {
				return false;
			}
			throw new CartAlreadyConvertedException(id, convertedOrderId);
		}
		requireMutationTime(now);
		status = CartStatus.CONVERTED;
		convertedOrderId = orderId;
		touch(now);
		return true;
	}

	public List<CartItem> checkoutSelection(Collection<UUID> selectedCartItemIds) {
		requireActive();
		Set<UUID> selectedIds = validateSelectionIds(selectedCartItemIds);
		List<CartItem> selected = items.stream().filter(item -> selectedIds.contains(item.id()))
				.sorted(Comparator.comparing(CartItem::id)).toList();
		if (selected.size() != selectedIds.size()) {
			throw new CartSelectionItemNotFoundException();
		}
		return selected;
	}

	public java.util.Optional<Cart> splitAndConvert(Collection<UUID> selectedCartItemIds,
			UUID orderId, UUID successorCartId, Collection<UUID> successorItemIds, Instant now) {
		Objects.requireNonNull(orderId, "Converted order id is required");
		Set<UUID> selectedIds = validateSelectionIds(selectedCartItemIds);
		if (status == CartStatus.CONVERTED) {
			if (!orderId.equals(convertedOrderId)) {
				throw new CartAlreadyConvertedException(id, convertedOrderId);
			}
			Set<UUID> convertedItemIds = items.stream().map(CartItem::id)
					.collect(java.util.stream.Collectors.toUnmodifiableSet());
			if (!convertedItemIds.equals(selectedIds)) {
				throw new CartSelectionMismatchException(id);
			}
			return java.util.Optional.empty();
		}

		List<CartItem> selected = checkoutSelection(selectedCartItemIds);
		List<CartItem> remaining = items.stream().filter(item -> !selectedIds.contains(item.id()))
				.sorted(Comparator.comparing(CartItem::id)).toList();
		List<UUID> newItemIds = List.copyOf(Objects.requireNonNull(successorItemIds,
				"Successor cart item ids are required"));
		Cart successor = null;
		if (remaining.isEmpty()) {
			if (successorCartId != null || !newItemIds.isEmpty()) {
				throw new DomainValidationException("A full conversion cannot create a successor cart");
			}
		} else {
			Objects.requireNonNull(successorCartId, "Successor cart id is required");
			validateSuccessorIds(successorCartId, newItemIds, remaining.size());
			successor = Cart.create(successorCartId, customerId, now);
			for (int index = 0; index < remaining.size(); index++) {
				CartItem source = remaining.get(index);
				successor.addItem(newItemIds.get(index), source.productVariantId(), source.quantity(), now);
			}
		}

		items.removeIf(item -> !selectedIds.contains(item.id()));
		if (items.size() != selected.size()) {
			throw new DomainValidationException("Cart selection partition is inconsistent");
		}
		convert(orderId, now);
		return java.util.Optional.ofNullable(successor);
	}

	public CartItem item(UUID itemId) {
		Objects.requireNonNull(itemId, "Cart item id is required");
		return items.stream().filter(item -> item.id().equals(itemId)).findFirst()
				.orElseThrow(() -> new CartItemNotFoundException(itemId));
	}

	private CartItem itemByVariant(UUID productVariantId) {
		return items.stream().filter(item -> item.productVariantId().equals(productVariantId))
				.findFirst().orElse(null);
	}

	private static Set<UUID> validateSelectionIds(Collection<UUID> source) {
		if (source == null || source.isEmpty()) {
			throw new EmptyCartSelectionException();
		}
		Set<UUID> selectedIds = new HashSet<>();
		for (UUID itemId : source) {
			if (itemId == null) {
				throw new CartSelectionItemNotFoundException();
			}
			if (!selectedIds.add(itemId)) {
				throw new DuplicateCartSelectionItemException();
			}
		}
		return selectedIds;
	}

	private void validateSuccessorIds(UUID successorCartId, List<UUID> newItemIds, int expectedSize) {
		if (successorCartId.equals(id)) {
			throw new DomainValidationException("Successor cart id must be new");
		}
		if (newItemIds.size() != expectedSize || newItemIds.stream().anyMatch(Objects::isNull)) {
			throw new DomainValidationException("Successor cart item ids do not match remaining items");
		}
		Set<UUID> ids = new HashSet<>(newItemIds);
		Set<UUID> currentIds = items.stream().map(CartItem::id)
				.collect(java.util.stream.Collectors.toUnmodifiableSet());
		if (ids.size() != newItemIds.size() || ids.contains(successorCartId)
				|| ids.stream().anyMatch(currentIds::contains)) {
			throw new DomainValidationException("Successor cart item ids must be new and unique");
		}
	}

	private ArrayList<CartItem> validateItems(List<CartItem> source) {
		if (source == null) {
			throw new DomainValidationException("Cart items are required");
		}
		ArrayList<CartItem> copy = new ArrayList<>(source);
		Set<UUID> itemIds = new HashSet<>();
		Set<UUID> variantIds = new HashSet<>();
		for (CartItem item : copy) {
			if (item == null) {
				throw new DomainValidationException("Cart items cannot contain null");
			}
			if (!id.equals(item.cartId())) {
				throw new DomainValidationException("Cart item belongs to another cart");
			}
			if (!itemIds.add(item.id())) {
				throw new DomainValidationException("Cart cannot contain duplicate item ids");
			}
			if (!variantIds.add(item.productVariantId())) {
				throw new DomainValidationException("Cart cannot contain duplicate product variants");
			}
			if (item.createdAt().isBefore(createdAt) || item.updatedAt().isAfter(updatedAt)) {
				throw new DomainValidationException("Cart item timestamps must be contained by cart timestamps");
			}
		}
		return copy;
	}

	private void validateConversionState() {
		if (status == CartStatus.ACTIVE && convertedOrderId != null) {
			throw new DomainValidationException("Active cart cannot reference a converted order");
		}
		if (status == CartStatus.CONVERTED && convertedOrderId == null) {
			throw new DomainValidationException("Converted cart requires an order id");
		}
	}

	private void requireActive() {
		if (status != CartStatus.ACTIVE) {
			throw new CartNotActiveException(id);
		}
	}

	private void touch(Instant now) {
		updatedAt = now;
	}

	private void requireMutationTime(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Cart update timestamp cannot move backwards");
		}
	}

	public UUID id() { return id; }
	public UUID customerId() { return customerId; }
	public CartStatus status() { return status; }
	public UUID convertedOrderId() { return convertedOrderId; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
	public long version() { return version; }
	public List<CartItem> items() { return List.copyOf(items); }
}
