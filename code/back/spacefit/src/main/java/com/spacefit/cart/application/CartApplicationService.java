package com.spacefit.cart.application;

import com.spacefit.cart.CartCheckoutApi;
import com.spacefit.cart.CartSnapshot;
import com.spacefit.cart.CartSnapshotItem;
import com.spacefit.cart.application.model.CartItemView;
import com.spacefit.cart.application.model.CartView;
import com.spacefit.cart.application.port.CartIdGenerator;
import com.spacefit.cart.application.port.CartRepository;
import com.spacefit.cart.domain.DomainValidationException;
import com.spacefit.cart.domain.cart.Cart;
import com.spacefit.cart.domain.cart.CartItem;
import com.spacefit.cart.domain.cart.CartQuantity;
import com.spacefit.cart.domain.cart.CartStatus;
import com.spacefit.catalog.CatalogItemRequest;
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
	private static final String CURRENCY = "BRL";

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
		return view(cart, quote(currentQuantities(cart), null));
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
		return view(carts.save(cart), quotes);
	}

	@Transactional
	public CartView changeItemQuantity(UUID customerId, UUID itemId, int quantity) {
		UUID ownerId = requireId(customerId, "Cart customer id is required");
		UUID ownedItemId = requireId(itemId, "Cart item id is required");
		CartQuantity changed = CartQuantity.of(quantity, maximumItemQuantity);
		Cart cart = activeCartForUpdate(ownerId);
		CartItem item = cart.item(ownedItemId);
		Map<UUID, Integer> quantities = currentQuantities(cart);
		quantities.put(item.productVariantId(), quantity);
		Map<UUID, CatalogQuote> quotes = quote(quantities, item.productVariantId());
		cart.changeQuantity(ownedItemId, changed, clock.instant());
		return view(carts.save(cart), quotes);
	}

	@Transactional
	public void removeItem(UUID customerId, UUID itemId) {
		Cart cart = activeCartForUpdate(requireId(customerId, "Cart customer id is required"));
		cart.removeItem(requireId(itemId, "Cart item id is required"), clock.instant());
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
	public CartSnapshot getActiveSnapshot(UUID customerId) {
		UUID ownerId = requireId(customerId, "Cart customer id is required");
		Cart cart = carts.findActiveByCustomerId(ownerId)
				.orElseThrow(() -> new ActiveCartNotFoundException(ownerId));
		return snapshot(cart);
	}

	@Override
	@Transactional
	public void markConverted(UUID cartId, long expectedVersion, UUID orderId) {
		UUID id = requireId(cartId, "Cart id is required");
		UUID convertedOrderId = requireId(orderId, "Order id is required");
		if (expectedVersion < 0) {
			throw new DomainValidationException("Expected cart version cannot be negative");
		}
		Cart cart = carts.findByIdForUpdate(id).orElseThrow(() -> new CartNotFoundException(id));
		if (cart.status() == CartStatus.CONVERTED) {
			cart.convert(convertedOrderId, clock.instant());
			return;
		}
		if (cart.version() != expectedVersion) {
			throw new CartConcurrentUpdateException(id, expectedVersion, cart.version());
		}
		if (cart.convert(convertedOrderId, clock.instant())) {
			carts.save(cart);
		}
	}

	private Cart activeCartForUpdate(UUID customerId) {
		return carts.findActiveByCustomerIdForUpdate(customerId)
				.orElseThrow(() -> new ActiveCartNotFoundException(customerId));
	}

	private Map<UUID, CatalogQuote> quote(Map<UUID, Integer> quantities, UUID requiredSellableVariant) {
		if (quantities.isEmpty()) {
			return Map.of();
		}
		List<CatalogItemRequest> request = quantities.entrySet().stream()
				.map(entry -> new CatalogItemRequest(entry.getKey(), entry.getValue())).toList();
		List<CatalogQuote> response = catalog.quoteVariants(request);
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
		}
		return result;
	}

	private static CartView view(Cart cart, Map<UUID, CatalogQuote> quotes) {
		BigDecimal subtotal = new BigDecimal("0.00");
		List<CartItemView> items = new java.util.ArrayList<>();
		for (CartItem item : cart.items()) {
			CatalogQuote quote = quotes.get(item.productVariantId());
			if (quote == null) {
				throw new CatalogQuoteMismatchException("Catalog quote is missing a cart variant");
			}
			BigDecimal unitPrice = normalizedPrice(quote.unitPrice());
			BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(item.quantity().value()))
					.setScale(2, RoundingMode.UNNECESSARY);
			subtotal = subtotal.add(lineTotal);
			items.add(new CartItemView(item.id(), quote.productId(), item.productVariantId(),
					quote.productName(), quote.sku(), item.quantity().value(), unitPrice,
					lineTotal, quote.availableQuantity(), quote.sellable()));
		}
		return new CartView(cart.id(), items, subtotal.setScale(2, RoundingMode.UNNECESSARY),
				CURRENCY, cart.updatedAt(), cart.version());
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

	private static CartSnapshot snapshot(Cart cart) {
		return new CartSnapshot(cart.id(), cart.version(), cart.customerId(), cart.items().stream()
				.map(item -> new CartSnapshotItem(item.productVariantId(), item.quantity().value())).toList());
	}

	private static UUID requireId(UUID id, String message) {
		return Objects.requireNonNull(id, message);
	}
}
