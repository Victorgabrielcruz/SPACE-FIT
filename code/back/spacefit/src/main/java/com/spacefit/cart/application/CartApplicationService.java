package com.spacefit.cart.application;

import com.spacefit.cart.CartCheckoutApi;
import com.spacefit.cart.CartSnapshot;
import com.spacefit.cart.CartSnapshotItem;
import com.spacefit.cart.application.model.CartView;
import com.spacefit.cart.application.port.CartIdGenerator;
import com.spacefit.cart.application.port.CartRepository;
import com.spacefit.cart.domain.DomainValidationException;
import com.spacefit.cart.domain.cart.Cart;
import com.spacefit.cart.domain.cart.CartItem;
import com.spacefit.cart.domain.cart.CartItemNotFoundException;
import com.spacefit.cart.domain.cart.CartQuantity;
import com.spacefit.cart.domain.cart.CartStatus;
import com.spacefit.catalog.CatalogItemRequest;
import com.spacefit.catalog.CatalogItemNotFoundException;
import com.spacefit.catalog.CatalogQueryApi;
import com.spacefit.catalog.CatalogQuote;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class CartApplicationService implements CartCheckoutApi {

	public static final int DEFAULT_MAXIMUM_ITEM_QUANTITY = 99;
	private final CartRepository carts;
	private final CartIdGenerator ids;
	private final CatalogQueryApi catalog;
	private final Clock clock;
	private final int maximumItemQuantity;

	public CartApplicationService(CartRepository carts, CartIdGenerator ids,
			CatalogQueryApi catalog, Clock clock) {
		this(carts, ids, catalog, clock, DEFAULT_MAXIMUM_ITEM_QUANTITY);
	}

	public CartApplicationService(CartRepository carts, CartIdGenerator ids,
			CatalogQueryApi catalog, Clock clock, int maximumItemQuantity) {
		this.carts = Objects.requireNonNull(carts, "Cart repository is required");
		this.ids = Objects.requireNonNull(ids, "Cart id generator is required");
		this.catalog = Objects.requireNonNull(catalog, "Catalog query API is required");
		this.clock = Objects.requireNonNull(clock, "Cart clock is required");
		if (maximumItemQuantity <= 0) {
			throw new DomainValidationException("Maximum cart item quantity must be positive");
		}
		this.maximumItemQuantity = maximumItemQuantity;
	}

	@Transactional
	public CartView getCart(UUID customerId) {
		UUID ownerId = requireId(customerId, "Cart customer id is required");
		Cart cart = carts.findActiveByCustomerId(ownerId)
				.orElseGet(() -> carts.save(Cart.create(ids.generate(), ownerId, clock.instant())));
		return CartViewMapper.toView(cart, quote(currentQuantities(cart), null));
	}

	@Transactional
	public CartView addItem(UUID customerId, UUID productVariantId, int quantity) {
		UUID ownerId = requireId(customerId, "Cart customer id is required");
		UUID variantId = requireId(productVariantId, "Cart variant id is required");
		CartQuantity increment = CartQuantity.of(quantity, maximumItemQuantity);
		Cart cart = carts.findActiveByCustomerIdForUpdate(ownerId)
				.orElseGet(() -> Cart.create(ids.generate(), ownerId, clock.instant()));
		int current = cart.items().stream()
				.filter(item -> item.productVariantId().equals(variantId))
				.mapToInt(item -> item.quantity().value()).findFirst().orElse(0);
		int proposed = current == 0 ? quantity
				: CartQuantity.of(current, maximumItemQuantity).plus(increment).value();
		Map<UUID, Integer> quantities = currentQuantities(cart);
		quantities.put(variantId, proposed);
		Map<UUID, CatalogQuote> quotes = quote(quantities, variantId);
		UUID itemId = cart.items().stream().filter(item -> item.productVariantId().equals(variantId))
				.map(CartItem::id).findFirst().orElseGet(ids::generate);
		cart.addItem(itemId, variantId, increment, clock.instant());
		return CartViewMapper.toView(carts.save(cart), quotes);
	}

	@Transactional
	public CartView changeItemQuantity(UUID customerId, UUID itemId, int quantity) {
		UUID ownerId = requireId(customerId, "Cart customer id is required");
		UUID ownedItemId = requireId(itemId, "Cart item id is required");
		CartQuantity changed = CartQuantity.of(quantity, maximumItemQuantity);
		Cart cart = ownedItemCartForUpdate(ownerId, ownedItemId);
		CartItem item = cart.item(ownedItemId);
		Map<UUID, Integer> quantities = currentQuantities(cart);
		quantities.put(item.productVariantId(), quantity);
		Map<UUID, CatalogQuote> quotes = quote(quantities, item.productVariantId());
		cart.changeQuantity(ownedItemId, changed, clock.instant());
		return CartViewMapper.toView(carts.save(cart), quotes);
	}

	@Transactional
	public void removeItem(UUID customerId, UUID itemId) {
		UUID ownerId = requireId(customerId, "Cart customer id is required");
		UUID ownedItemId = requireId(itemId, "Cart item id is required");
		Cart cart = ownedItemCartForUpdate(ownerId, ownedItemId);
		cart.removeItem(ownedItemId, clock.instant());
		carts.save(cart);
	}

	@Transactional
	public void clear(UUID customerId) {
		Cart cart = activeCartForUpdate(requireId(customerId, "Cart customer id is required"));
		cart.clear(clock.instant());
		carts.save(cart);
	}

	@Override
	@Transactional(readOnly = true)
	public CartSnapshot getCheckoutSnapshot(UUID customerId, Collection<UUID> selectedCartItemIds) {
		UUID ownerId = requireId(customerId, "Cart customer id is required");
		Cart cart = carts.findActiveByCustomerId(ownerId)
				.orElseThrow(() -> new ActiveCartNotFoundException(ownerId));
		return snapshot(cart, selectedCartItemIds);
	}

	@Override
	@Transactional
	public void convertSelection(UUID customerId, UUID cartId, long expectedVersion, UUID orderId,
			Collection<UUID> selectedCartItemIds) {
		UUID ownerId = requireId(customerId, "Cart customer id is required");
		UUID id = requireId(cartId, "Cart id is required");
		UUID convertedOrderId = requireId(orderId, "Order id is required");
		if (expectedVersion < 0) {
			throw new DomainValidationException("Expected cart version cannot be negative");
		}
		Cart cart = carts.findByIdAndCustomerIdForUpdate(id, ownerId)
				.orElseThrow(CartOwnershipException::new);
		if (cart.status() == CartStatus.CONVERTED) {
			cart.splitAndConvert(selectedCartItemIds, convertedOrderId, null, List.of(), clock.instant());
			return;
		}
		List<CartItem> selected = cart.checkoutSelection(selectedCartItemIds);
		if (cart.version() != expectedVersion) {
			throw new CartConcurrentUpdateException(id, expectedVersion, cart.version());
		}
		int remainingItemCount = cart.items().size() - selected.size();
		UUID successorCartId = remainingItemCount == 0 ? null : ids.generate();
		List<UUID> successorItemIds = java.util.stream.Stream.generate(ids::generate)
				.limit(remainingItemCount).toList();
		Cart successor = cart.splitAndConvert(selectedCartItemIds, convertedOrderId,
				successorCartId, successorItemIds, clock.instant()).orElse(null);
		carts.saveConversion(cart, successor);
	}

	private Cart activeCartForUpdate(UUID customerId) {
		return carts.findActiveByCustomerIdForUpdate(customerId)
				.orElseThrow(() -> new ActiveCartNotFoundException(customerId));
	}

	private Cart ownedItemCartForUpdate(UUID customerId, UUID itemId) {
		return carts.findActiveByCustomerIdAndItemIdForUpdate(customerId, itemId)
				.orElseThrow(() -> new CartItemNotFoundException(itemId));
	}

	private Map<UUID, CatalogQuote> quote(Map<UUID, Integer> quantities, UUID requiredSellableVariant) {
		if (quantities.isEmpty()) {
			return Map.of();
		}
		List<CatalogItemRequest> request = quantities.entrySet().stream()
				.map(entry -> new CatalogItemRequest(entry.getKey(), entry.getValue())).toList();
		List<CatalogQuote> response;
		try {
			response = catalog.quoteVariants(request);
		} catch (CatalogItemNotFoundException exception) {
			throw exception;
		} catch (RuntimeException exception) {
			throw new CatalogQuoteUnavailableException(exception);
		}
		if (response == null) {
			throw new CatalogQuoteMismatchException("Catalog returned no quote response");
		}
		Map<UUID, CatalogQuote> byVariant = indexQuotes(response, quantities);
		if (!byVariant.keySet().equals(quantities.keySet())) {
			throw new CatalogQuoteMismatchException("Catalog quote does not match cart variants");
		}
		if (requiredSellableVariant != null && !byVariant.get(requiredSellableVariant).sellable()) {
			throw new VariantUnavailableForCartException(requiredSellableVariant,
					quantities.get(requiredSellableVariant));
		}
		return byVariant;
	}

	private static Map<UUID, CatalogQuote> indexQuotes(Collection<CatalogQuote> quotes,
			Map<UUID, Integer> quantities) {
		Map<UUID, CatalogQuote> result = new LinkedHashMap<>();
		for (CatalogQuote quote : quotes) {
			if (quote == null || quote.productVariantId() == null
					|| !quantities.containsKey(quote.productVariantId())) {
				throw new CatalogQuoteMismatchException("Catalog quote contains an unexpected variant");
			}
			if (quote.productId() == null || quote.productName() == null || quote.productName().isBlank()
					|| quote.sku() == null || quote.sku().isBlank()) {
				throw new CatalogQuoteMismatchException("Catalog quote contains incomplete product data");
			}
			if (result.putIfAbsent(quote.productVariantId(), quote) != null) {
				throw new CatalogQuoteMismatchException("Catalog quote contains a duplicate variant");
			}
			if (quote.requestedQuantity() != quantities.get(quote.productVariantId())) {
				throw new CatalogQuoteMismatchException("Catalog quote quantity does not match cart quantity");
			}
			normalizedPrice(quote.unitPrice());
			if (quote.availableQuantity() < 0) {
				throw new CatalogQuoteMismatchException("Catalog availability cannot be negative");
			}
			if (quote.sellable() && quote.availableQuantity() < quote.requestedQuantity()) {
				throw new CatalogQuoteMismatchException(
						"Catalog quote cannot be sellable below the requested availability");
			}
		}
		return result;
	}

	private static BigDecimal normalizedPrice(BigDecimal price) {
		if (price == null || price.signum() < 0) {
			throw new CatalogQuoteMismatchException("Catalog unit price must be non-negative");
		}
		try {
			return price.setScale(2, RoundingMode.UNNECESSARY);
		} catch (ArithmeticException exception) {
			throw new CatalogQuoteMismatchException("Catalog unit price must have at most two decimal places");
		}
	}

	private static Map<UUID, Integer> currentQuantities(Cart cart) {
		Map<UUID, Integer> quantities = new LinkedHashMap<>();
		cart.items().forEach(item -> quantities.put(item.productVariantId(), item.quantity().value()));
		return quantities;
	}

	private static CartSnapshot snapshot(Cart cart, Collection<UUID> selectedCartItemIds) {
		return new CartSnapshot(cart.id(), cart.version(), cart.customerId(),
				cart.checkoutSelection(selectedCartItemIds).stream()
						.map(item -> new CartSnapshotItem(item.id(), item.productVariantId(),
								item.quantity().value()))
						.toList());
	}

	private static UUID requireId(UUID id, String message) {
		if (id == null) {
			throw new DomainValidationException(message);
		}
		return id;
	}
}
