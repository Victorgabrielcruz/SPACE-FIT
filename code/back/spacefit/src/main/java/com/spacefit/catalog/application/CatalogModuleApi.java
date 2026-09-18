package com.spacefit.catalog.application;

import com.spacefit.catalog.CatalogInventoryApi;
import com.spacefit.catalog.CatalogInventoryMovement;
import com.spacefit.catalog.CatalogItemNotFoundException;
import com.spacefit.catalog.CatalogItemRequest;
import com.spacefit.catalog.CatalogOrderQuote;
import com.spacefit.catalog.CatalogProductSnapshot;
import com.spacefit.catalog.CatalogQueryApi;
import com.spacefit.catalog.CatalogQuote;
import com.spacefit.catalog.CatalogReservationResult;
import com.spacefit.catalog.CatalogSalesApi;
import com.spacefit.catalog.CatalogSalesItem;
import com.spacefit.catalog.CatalogStockSnapshot;
import com.spacefit.catalog.CatalogVariantSnapshot;
import com.spacefit.catalog.application.model.MovementView;
import com.spacefit.catalog.application.model.ProductView;
import com.spacefit.catalog.application.model.ReservationCommand;
import com.spacefit.catalog.application.model.ReservationView;
import com.spacefit.catalog.application.model.StockItemInput;
import com.spacefit.catalog.application.model.VariantView;
import com.spacefit.catalog.application.port.CatalogCorrelationScope;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Fachada (adapter de entrada) que expõe o módulo {@code catalog} para os demais módulos do
 * monólito através dos contratos públicos {@link CatalogQueryApi}, {@link CatalogInventoryApi}
 * e {@link CatalogSalesApi}. Orquestra {@link CatalogQueryService} (consultas) e
 * {@link StockReservationApplicationService} (reserva/consumo/liberação de estoque),
 * traduzindo os modelos internos de aplicação para os DTOs públicos de integração e propagando
 * o escopo de correlação ({@link CatalogCorrelationScope}) das chamadas entre módulos.
 */
@Service
public class CatalogModuleApi implements CatalogQueryApi, CatalogInventoryApi, CatalogSalesApi {

	private final CatalogQueryService queries;
	private final StockReservationApplicationService inventory;
	private final CatalogCorrelationScope correlations;

	/**
	 * @param queries serviço de consulta do catálogo
	 * @param inventory serviço de reservas e baixas de estoque
	 * @param correlations escopo técnico de ator e correlação entre módulos
	 */
	public CatalogModuleApi(CatalogQueryService queries, StockReservationApplicationService inventory,
			CatalogCorrelationScope correlations) {
		this.queries = queries;
		this.inventory = inventory;
		this.correlations = correlations;
	}

	/**
	 * Cota variantes solicitadas por outro módulo, delegando a {@link CatalogQueryService} e
	 * convertendo o resultado interno para o contrato público {@link CatalogQuote}.
	 *
	 * @param items itens (variante + quantidade) a cotar
	 * @return lista de cotações públicas por variante
	 * @throws com.spacefit.CatalogItemNotFoundException se alguma variante não for encontrada
	 */
	@Override
	public List<CatalogQuote> quoteVariants(Collection<CatalogItemRequest> items) {
		try {
			return queries.quoteVariants(inputs(items)).stream().map(quote -> new CatalogQuote(
					quote.productId(), quote.productVariantId(), quote.productName(), quote.sku(), quote.imageUrl(),
					quote.unitPrice(), quote.requestedQuantity(), quote.availableQuantity(), quote.sellable())).toList();
		} catch (CatalogResourceNotFoundException exception) {
			throw new CatalogItemNotFoundException(exception.getMessage());
		}
	}

	/**
	 * Obtém a foto (snapshot) pública de um produto e suas variantes.
	 *
	 * @param productId identificador do produto
	 * @return snapshot público do produto
	 * @throws CatalogResourceNotFoundException se o produto não existir
	 */
	@Override
	public CatalogProductSnapshot getProduct(UUID productId) {
		try {
			return product(queries.getProduct(productId));
		} catch (CatalogResourceNotFoundException exception) {
			throw new CatalogItemNotFoundException(exception.getMessage());
		}
	}

	/**
	 * Localiza uma variante pública por SKU, código de barras ou código/barras de label.
	 *
	 * @param identifier identificador textual da variante
	 * @return snapshot público da variante encontrada
	 * @throws CatalogResourceNotFoundException se nenhuma variante corresponder ao identificador
	 */
	@Override
	public CatalogVariantSnapshot findVariant(String identifier) {
		VariantView variant = queries.findVariant(identifier);
		ProductView product = queries.getProduct(variant.productId());
		return variant(product, variant);
	}

	/**
	 * Lista os snapshots públicos de estoque abaixo do mínimo configurado.
	 *
	 * @return lista de snapshots de estoque com baixo nível de estoque
	 */
	@Override
	public List<CatalogStockSnapshot> lowStock() {
		return queries.lowStock().stream().map(stock -> new CatalogStockSnapshot(stock.productVariantId(),
				stock.quantity(), stock.reservedQuantity(), stock.availableQuantity(), stock.minimumStock(),
				stock.lowStock())).toList();
	}

	/**
	 * Cota itens para um pedido de venda (order), incluindo preço, custo e disponibilidade.
	 *
	 * @param items itens (variante + quantidade) a cotar
	 * @return lista de cotações de pedido
	 */
	@Override
	public List<CatalogOrderQuote> quoteForOrder(Collection<CatalogItemRequest> items) {
		return queries.quoteVariants(inputs(items)).stream().map(quote -> new CatalogOrderQuote(
				quote.productId(), quote.productVariantId(), quote.productName(), quote.sku(), quote.unitPrice(),
				quote.unitCost(), quote.requestedQuantity(), quote.availableQuantity(), quote.sellable())).toList();
	}

	/**
	 * Reserva estoque para uma referência externa (ex.: pedido), delegando a
	 * {@link StockReservationApplicationService#reserve} dentro do escopo de correlação da
	 * requisição, de forma idempotente por tipo/id de referência.
	 *
	 * @param referenceType tipo da referência externa (ex.: "ORDER")
	 * @param referenceId identificador da referência externa
	 * @param items itens (variante + quantidade) a reservar
	 * @param actorId identificador do ator responsável pela operação
	 * @param correlationId identificador de correlação da requisição entre módulos
	 * @return resultado público da reserva de estoque
	 * @throws com.spacefit.catalog.domain.stock.InsufficientStockException se não houver
	 *         estoque disponível suficiente
	 */
	@Override
	public CatalogReservationResult reserve(String referenceType, UUID referenceId,
			Collection<CatalogItemRequest> items, UUID actorId, UUID correlationId) {
		requireInvocation(actorId, correlationId);
		return correlations.withCorrelation(correlationId, () -> reservation(inventory.reserve(
				new ReservationCommand(referenceType, referenceId, inputs(items), actorId))));
	}

	/**
	 * Consome (efetiva) uma reserva de estoque previamente feita, delegando a
	 * {@link StockReservationApplicationService#consume}.
	 *
	 * @param referenceType tipo da referência externa associada à reserva
	 * @param referenceId identificador da referência externa associada à reserva
	 * @param actorId identificador do ator responsável pela operação
	 * @param correlationId identificador de correlação da requisição entre módulos
	 * @return resultado público da reserva consumida
	 * @throws CatalogResourceNotFoundException se a reserva não existir
	 */
	@Override
	public CatalogReservationResult consumeReservation(String referenceType, UUID referenceId,
			UUID actorId, UUID correlationId) {
		requireInvocation(actorId, correlationId);
		return correlations.withCorrelation(correlationId,
				() -> reservation(inventory.consume(referenceType, referenceId, actorId)));
	}

	/**
	 * Libera uma reserva de estoque previamente feita, devolvendo a quantidade reservada ao
	 * estoque disponível, delegando a {@link StockReservationApplicationService#release}.
	 *
	 * @param referenceType tipo da referência externa associada à reserva
	 * @param referenceId identificador da referência externa associada à reserva
	 * @param actorId identificador do ator responsável pela operação
	 * @param correlationId identificador de correlação da requisição entre módulos
	 * @return resultado público da reserva liberada
	 * @throws CatalogResourceNotFoundException se a reserva não existir
	 */
	@Override
	public CatalogReservationResult releaseReservation(String referenceType, UUID referenceId,
			UUID actorId, UUID correlationId) {
		requireInvocation(actorId, correlationId);
		return correlations.withCorrelation(correlationId,
				() -> reservation(inventory.release(referenceType, referenceId, actorId)));
	}

	/**
	 * Pesquisa itens vendáveis para o ponto de venda (PDV), delegando a
	 * {@link CatalogQueryService#searchForSales}.
	 *
	 * @param query termo de busca (SKU, código de barras, label ou texto livre)
	 * @param limit quantidade máxima de itens a retornar
	 * @return lista pública de itens de venda correspondentes
	 */
	@Override
	public List<CatalogSalesItem> search(String query, int limit) {
		return queries.searchForSales(query, limit).stream().map(CatalogModuleApi::salesItem).toList();
	}

	/**
	 * Cota itens para uma venda no PDV, delegando a {@link CatalogQueryService#quoteForSales}.
	 *
	 * @param items itens (variante + quantidade) a cotar
	 * @return lista pública de itens de venda cotados
	 * @throws CatalogResourceNotFoundException se alguma variante não for encontrada
	 */
	@Override
	public List<CatalogSalesItem> quoteForSale(Collection<CatalogItemRequest> items) {
		return queries.quoteForSales(inputs(items)).stream().map(CatalogModuleApi::salesItem).toList();
	}

	/**
	 * Consome estoque diretamente (sem reserva prévia) para uma venda de balcão (contra
	 * recibo), delegando a {@link StockReservationApplicationService#consumeCounterSale}, de
	 * forma idempotente por id de venda.
	 *
	 * @param saleId identificador da venda de balcão
	 * @param items itens (variante + quantidade) consumidos
	 * @param actorId identificador do ator responsável pela operação
	 * @param correlationId identificador de correlação da requisição entre módulos
	 * @return lista pública de movimentos de estoque gerados
	 * @throws com.spacefit.catalog.domain.stock.InsufficientStockException se não houver
	 *         estoque disponível suficiente
	 */
	@Override
	public List<CatalogInventoryMovement> consumeCounterSale(UUID saleId,
			Collection<CatalogItemRequest> items, UUID actorId, UUID correlationId) {
		Objects.requireNonNull(saleId, "Sale id is required");
		requireInvocation(actorId, correlationId);
		return correlations.withCorrelation(correlationId, () -> inventory.consumeCounterSale(
				saleId, inputs(items), actorId).stream().map(CatalogModuleApi::movement).toList());
	}

	/** Converte e valida os itens públicos recebidos para o modelo interno de entrada de estoque. */
	private static List<StockItemInput> inputs(Collection<CatalogItemRequest> items) {
		if (items == null || items.isEmpty()) {
			throw new IllegalArgumentException("Catalog operation requires at least one item");
		}
		return items.stream().map(item -> {
			Objects.requireNonNull(item, "Catalog items cannot contain null");
			return new StockItemInput(item.productVariantId(), item.quantity());
		}).toList();
	}

	/** Garante que o ator e o id de correlação foram informados para operações de mutação entre módulos. */
	private static void requireInvocation(UUID actorId, UUID correlationId) {
		Objects.requireNonNull(actorId, "Catalog operation actor id is required");
		Objects.requireNonNull(correlationId, "Catalog operation correlation id is required");
	}

	/** Converte a visão interna de produto para o snapshot público, incluindo suas variantes. */
	private static CatalogProductSnapshot product(ProductView product) {
		return new CatalogProductSnapshot(product.id(), product.categoryId(), product.name(), product.brand(),
				product.active(), product.variants().stream().map(value -> variant(product, value)).toList());
	}

	/** Converte a visão interna de variante para o snapshot público, resolvendo o preço efetivo. */
	private static CatalogVariantSnapshot variant(ProductView product, VariantView variant) {
		var price = variant.price() != null ? variant.price()
				: product.promotionalPrice() != null ? product.promotionalPrice() : product.price();
		return new CatalogVariantSnapshot(variant.id(), variant.sku(), variant.color(), variant.size(),
				variant.barcode(), price, variant.active());
	}

	/** Converte a visão interna de reserva para o resultado público de reserva de estoque. */
	private static CatalogReservationResult reservation(ReservationView reservation) {
		return new CatalogReservationResult(reservation.id(), reservation.referenceType(),
				reservation.referenceId(), reservation.status().name(), reservation.createdAt(),
				reservation.consumedAt(), reservation.releasedAt(), reservation.items().stream()
						.map(item -> new CatalogItemRequest(item.productVariantId(), item.quantity())).toList());
	}

	/** Converte a visão interna de movimento de estoque para o modelo público de movimento. */
	private static CatalogInventoryMovement movement(MovementView movement) {
		return new CatalogInventoryMovement(movement.id(), movement.productVariantId(), movement.type().name(),
				movement.quantity(), movement.previousQuantity(), movement.newQuantity(),
				movement.previousReservedQuantity(), movement.newReservedQuantity(), movement.referenceType(),
				movement.referenceId(), movement.createdAt());
	}

	/** Converte a visão interna de item de venda para o modelo público de item de venda. */
	private static CatalogSalesItem salesItem(com.spacefit.catalog.application.model.SalesItemView item) {
		return new CatalogSalesItem(item.productId(), item.productVariantId(), item.productName(), item.sku(),
				item.color(), item.size(), item.unitPrice(), item.unitCost(), item.availableQuantity(), item.sellable());
	}
}
