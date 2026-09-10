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

/**
 * Raiz do agregado de carrinho e guardião de todas as suas invariantes.
 *
 * <p>Somente carrinhos ativos podem ser alterados. Cada variante aparece no
 * máximo uma vez e cada item pertence ao mesmo carrinho. Durante um checkout
 * parcial, os itens escolhidos permanecem neste agregado convertido e os
 * demais são copiados para um novo carrinho ativo.</p>
 */
public final class Cart {

	private final UUID id;
	private final UUID customerId;
	private CartStatus status;
	private UUID convertedOrderId;
	private final Instant createdAt;
	private Instant updatedAt;
	private long version;
	private final List<CartItem> items;

	/** Constrói ou restaura o agregado, validando estado, datas, versão e itens. */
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

	/**
	 * Abre um carrinho ativo e vazio para um cliente.
	 *
	 * @param id identificador do novo carrinho
	 * @param customerId identificador de seu proprietário
	 * @param now instante de criação
	 * @return novo carrinho ativo
	 */
	public static Cart create(UUID id, UUID customerId, Instant now) {
		return new Cart(id, customerId, CartStatus.ACTIVE, null, now, now, 0, List.of());
	}

	/**
	 * Reconstitui um agregado persistido e reaplica todas as invariantes.
	 *
	 * @param id identificador do carrinho
	 * @param customerId proprietário
	 * @param status estado do ciclo de vida
	 * @param convertedOrderId pedido gerado, obrigatório apenas quando convertido
	 * @param createdAt instante de criação
	 * @param updatedAt instante da última atualização
	 * @param version versão usada no controle de concorrência
	 * @param items itens persistidos
	 * @return carrinho restaurado
	 */
	public static Cart restore(UUID id, UUID customerId, CartStatus status, UUID convertedOrderId,
			Instant createdAt, Instant updatedAt, long version, List<CartItem> items) {
		return new Cart(id, customerId, status, convertedOrderId, createdAt, updatedAt, version, items);
	}

	/**
	 * Adiciona uma variante ou incrementa o item já existente para ela.
	 *
	 * @param itemId identificador a usar somente se um novo item for necessário
	 * @param productVariantId variante a incluir
	 * @param quantity quantidade a acrescentar
	 * @param now instante da mutação
	 * @return item criado ou incrementado
	 * @throws CartNotActiveException se o carrinho já estiver convertido
	 */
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

	/**
	 * Altera a quantidade absoluta de um item existente.
	 *
	 * @param itemId item a alterar
	 * @param quantity nova quantidade
	 * @param now instante da mutação
	 * @return item alterado
	 */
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

	/**
	 * Remove um item do carrinho ativo.
	 *
	 * @param itemId item a remover
	 * @param now instante da mutação
	 * @return item removido
	 */
	public CartItem removeItem(UUID itemId, Instant now) {
		requireActive();
		CartItem removed = item(itemId);
		requireMutationTime(now);
		items.remove(removed);
		touch(now);
		return removed;
	}

	/**
	 * Remove todos os itens; não altera a versão quando o carrinho já está vazio.
	 *
	 * @param now instante da mutação
	 */
	public void clear(Instant now) {
		requireActive();
		if (!items.isEmpty()) {
			requireMutationTime(now);
			items.clear();
			touch(now);
		}
	}

	/**
	 * Marca o carrinho como convertido para um pedido.
	 *
	 * <p>A repetição com o mesmo pedido é idempotente. Outro pedido produz
	 * conflito para impedir dupla conversão.</p>
	 *
	 * @param orderId identificador do pedido originado
	 * @param now instante da conversão
	 * @return {@code true} se converteu agora; {@code false} em repetição idempotente
	 */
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

	/**
	 * Valida e devolve os itens escolhidos para checkout em ordem determinística.
	 *
	 * @param selectedCartItemIds identificadores selecionados pelo cliente
	 * @return cópia imutável dos itens selecionados, ordenada por identificador
	 * @throws EmptyCartSelectionException se a seleção estiver vazia
	 * @throws DuplicateCartSelectionItemException se houver identificadores repetidos
	 * @throws CartSelectionItemNotFoundException se algum item não pertencer ao carrinho
	 */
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

	/**
	 * Converte a seleção e, quando necessário, cria um carrinho sucessor com os itens restantes.
	 *
	 * @param selectedCartItemIds itens que formarão o pedido
	 * @param orderId pedido que receberá a seleção
	 * @param successorCartId identificador do sucessor, ou {@code null} na conversão integral
	 * @param successorItemIds novos identificadores para os itens restantes
	 * @param now instante comum à conversão e à criação do sucessor
	 * @return sucessor ativo quando a conversão é parcial; vazio quando integral ou idempotente
	 * @throws CartSelectionMismatchException se uma repetição usar seleção diferente
	 */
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

	/**
	 * Localiza um item por seu identificador.
	 *
	 * @param itemId identificador procurado
	 * @return item pertencente ao agregado
	 * @throws CartItemNotFoundException se ele não existir
	 */
	public CartItem item(UUID itemId) {
		Objects.requireNonNull(itemId, "Cart item id is required");
		return items.stream().filter(item -> item.id().equals(itemId)).findFirst()
				.orElseThrow(() -> new CartItemNotFoundException(itemId));
	}

	/** Localiza internamente o item de uma variante ou devolve {@code null}. */
	private CartItem itemByVariant(UUID productVariantId) {
		return items.stream().filter(item -> item.productVariantId().equals(productVariantId))
				.findFirst().orElse(null);
	}

	/** Valida presença, nulidade e unicidade dos identificadores selecionados. */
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

	/** Garante que carrinho e itens sucessores recebam identificadores novos e suficientes. */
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

	/** Valida pertencimento, unicidade e coerência temporal dos itens restaurados. */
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

	/** Garante a coerência entre status e identificador do pedido convertido. */
	private void validateConversionState() {
		if (status == CartStatus.ACTIVE && convertedOrderId != null) {
			throw new DomainValidationException("Active cart cannot reference a converted order");
		}
		if (status == CartStatus.CONVERTED && convertedOrderId == null) {
			throw new DomainValidationException("Converted cart requires an order id");
		}
	}

	/** Impede mutações depois que o carrinho foi convertido. */
	private void requireActive() {
		if (status != CartStatus.ACTIVE) {
			throw new CartNotActiveException(id);
		}
	}

	/** Atualiza o instante do agregado após uma mutação efetiva. */
	private void touch(Instant now) {
		updatedAt = now;
	}

	/** Impede que uma mutação faça o relógio do agregado retroceder. */
	private void requireMutationTime(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Cart update timestamp cannot move backwards");
		}
	}

	/** @return identificador do carrinho */
	public UUID id() { return id; }
	/** @return identificador do cliente proprietário */
	public UUID customerId() { return customerId; }
	/** @return estado atual do carrinho */
	public CartStatus status() { return status; }
	/** @return pedido originado, ou {@code null} enquanto ativo */
	public UUID convertedOrderId() { return convertedOrderId; }
	/** @return instante de criação */
	public Instant createdAt() { return createdAt; }
	/** @return instante da última mutação */
	public Instant updatedAt() { return updatedAt; }
	/** @return versão persistente usada no controle otimista */
	public long version() { return version; }
	/** @return cópia imutável dos itens do agregado */
	public List<CartItem> items() { return List.copyOf(items); }
}
