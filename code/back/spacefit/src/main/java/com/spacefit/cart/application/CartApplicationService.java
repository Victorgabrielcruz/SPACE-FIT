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

/**
 * Orquestra os casos de uso do carrinho e a integração síncrona com o Catalog.
 *
 * <p>As mutações carregam o agregado com bloqueio, validam a disponibilidade
 * atual da variante e persistem a nova versão. Leituras enriquecem os itens com
 * preço e apresentação atuais, pois o Cart não duplica esses dados.</p>
 */
public class CartApplicationService implements CartCheckoutApi {

	/** Limite padrão de unidades de uma mesma variante. */
	public static final int DEFAULT_MAXIMUM_ITEM_QUANTITY = 99;
	private final CartRepository carts;
	private final CartIdGenerator ids;
	private final CatalogQueryApi catalog;
	private final Clock clock;
	private final int maximumItemQuantity;

	/**
	 * Cria o serviço usando o limite padrão de itens.
	 *
	 * @param carts porta de persistência
	 * @param ids gerador de identificadores
	 * @param catalog API de consulta do catálogo
	 * @param clock relógio da aplicação
	 */
	public CartApplicationService(CartRepository carts, CartIdGenerator ids,
			CatalogQueryApi catalog, Clock clock) {
		this(carts, ids, catalog, clock, DEFAULT_MAXIMUM_ITEM_QUANTITY);
	}

	/**
	 * Cria o serviço com limite de quantidade configurável.
	 *
	 * @param carts porta de persistência
	 * @param ids gerador de identificadores
	 * @param catalog API de consulta do catálogo
	 * @param clock relógio da aplicação
	 * @param maximumItemQuantity máximo de unidades por variante
	 */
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

	/**
	 * Consulta o carrinho ativo, criando-o de forma preguiçosa quando ainda não existe.
	 *
	 * @param customerId cliente autenticado
	 * @return visão enriquecida com a cotação atual
	 */
	@Transactional
	public CartView getCart(UUID customerId) {
		UUID ownerId = requireId(customerId, "Cart customer id is required");
		Cart cart = carts.findActiveByCustomerId(ownerId)
				.orElseGet(() -> carts.save(Cart.create(ids.generate(), ownerId, clock.instant())));
		return CartViewMapper.toView(cart, quote(currentQuantities(cart), null));
	}

	/**
	 * Adiciona unidades de uma variante após confirmar sua disponibilidade no Catalog.
	 *
	 * @param customerId cliente autenticado
	 * @param productVariantId variante solicitada
	 * @param quantity quantidade incremental
	 * @return visão atualizada do carrinho
	 */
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

	/**
	 * Define a quantidade absoluta de um item após nova validação no Catalog.
	 *
	 * @param customerId cliente autenticado
	 * @param itemId item pertencente ao carrinho ativo
	 * @param quantity nova quantidade
	 * @return visão atualizada do carrinho
	 */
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

	/**
	 * Remove um item do carrinho ativo do cliente.
	 *
	 * @param customerId cliente autenticado
	 * @param itemId item a remover
	 */
	@Transactional
	public void removeItem(UUID customerId, UUID itemId) {
		UUID ownerId = requireId(customerId, "Cart customer id is required");
		UUID ownedItemId = requireId(itemId, "Cart item id is required");
		Cart cart = ownedItemCartForUpdate(ownerId, ownedItemId);
		cart.removeItem(ownedItemId, clock.instant());
		carts.save(cart);
	}

	/**
	 * Esvazia o carrinho ativo do cliente sem excluir o agregado.
	 *
	 * @param customerId cliente autenticado
	 */
	@Transactional
	public void clear(UUID customerId) {
		Cart cart = activeCartForUpdate(requireId(customerId, "Cart customer id is required"));
		cart.clear(clock.instant());
		carts.save(cart);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(readOnly = true)
	public CartSnapshot getCheckoutSnapshot(UUID customerId, Collection<UUID> selectedCartItemIds) {
		UUID ownerId = requireId(customerId, "Cart customer id is required");
		Cart cart = carts.findActiveByCustomerId(ownerId)
				.orElseThrow(() -> new ActiveCartNotFoundException(ownerId));
		return snapshot(cart, selectedCartItemIds);
	}

	/** {@inheritDoc} */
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

	/** Carrega o carrinho ativo com bloqueio de escrita. */
	private Cart activeCartForUpdate(UUID customerId) {
		return carts.findActiveByCustomerIdForUpdate(customerId)
				.orElseThrow(() -> new ActiveCartNotFoundException(customerId));
	}

	/** Carrega com bloqueio o carrinho ativo que contém o item e oculta outros proprietários. */
	private Cart ownedItemCartForUpdate(UUID customerId, UUID itemId) {
		return carts.findActiveByCustomerIdAndItemIdForUpdate(customerId, itemId)
				.orElseThrow(() -> new CartItemNotFoundException(itemId));
	}

	/**
	 * Solicita e valida uma cotação completa para todas as quantidades informadas.
	 *
	 * @param quantities quantidades por variante
	 * @param requiredSellableVariant variante que obrigatoriamente deve estar vendável, se houver
	 * @return cotações indexadas por variante
	 */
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

	/** Valida identidade, completude, quantidade e disponibilidade das cotações recebidas. */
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

	/** Normaliza um preço monetário para duas casas sem arredondamento implícito. */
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

	/** Converte os itens do agregado em quantidades indexadas por variante. */
	private static Map<UUID, Integer> currentQuantities(Cart cart) {
		Map<UUID, Integer> quantities = new LinkedHashMap<>();
		cart.items().forEach(item -> quantities.put(item.productVariantId(), item.quantity().value()));
		return quantities;
	}

	/** Monta a fotografia versionada da seleção validada pelo agregado. */
	private static CartSnapshot snapshot(Cart cart, Collection<UUID> selectedCartItemIds) {
		return new CartSnapshot(cart.id(), cart.version(), cart.customerId(),
				cart.checkoutSelection(selectedCartItemIds).stream()
						.map(item -> new CartSnapshotItem(item.id(), item.productVariantId(),
								item.quantity().value()))
						.toList());
	}

	/** Exige um identificador e converte ausência em erro de validação de domínio. */
	private static UUID requireId(UUID id, String message) {
		if (id == null) {
			throw new DomainValidationException(message);
		}
		return id;
	}
}
