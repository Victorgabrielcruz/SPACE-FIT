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

@Service
public class CatalogModuleApi implements CatalogQueryApi, CatalogInventoryApi, CatalogSalesApi {

	private final CatalogQueryService queries;
	private final StockReservationApplicationService inventory;
	private final CatalogCorrelationScope correlations;

	public CatalogModuleApi(CatalogQueryService queries, StockReservationApplicationService inventory,
			CatalogCorrelationScope correlations) {
		this.queries = queries;
		this.inventory = inventory;
		this.correlations = correlations;
	}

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

	@Override
	public CatalogProductSnapshot getProduct(UUID productId) {
		return product(queries.getProduct(productId));
	}

	@Override
	public CatalogVariantSnapshot findVariant(String identifier) {
		VariantView variant = queries.findVariant(identifier);
		ProductView product = queries.getProduct(variant.productId());
		return variant(product, variant);
	}

	@Override
	public List<CatalogStockSnapshot> lowStock() {
		return queries.lowStock().stream().map(stock -> new CatalogStockSnapshot(stock.productVariantId(),
				stock.quantity(), stock.reservedQuantity(), stock.availableQuantity(), stock.minimumStock(),
				stock.lowStock())).toList();
	}

	@Override
	public List<CatalogOrderQuote> quoteForOrder(Collection<CatalogItemRequest> items) {
		return queries.quoteVariants(inputs(items)).stream().map(quote -> new CatalogOrderQuote(
				quote.productId(), quote.productVariantId(), quote.productName(), quote.sku(), quote.unitPrice(),
				quote.unitCost(), quote.requestedQuantity(), quote.availableQuantity(), quote.sellable())).toList();
	}

	@Override
	public CatalogReservationResult reserve(String referenceType, UUID referenceId,
			Collection<CatalogItemRequest> items, UUID actorId, UUID correlationId) {
		requireInvocation(actorId, correlationId);
		return correlations.withCorrelation(correlationId, () -> reservation(inventory.reserve(
				new ReservationCommand(referenceType, referenceId, inputs(items), actorId))));
	}

	@Override
	public CatalogReservationResult consumeReservation(String referenceType, UUID referenceId,
			UUID actorId, UUID correlationId) {
		requireInvocation(actorId, correlationId);
		return correlations.withCorrelation(correlationId,
				() -> reservation(inventory.consume(referenceType, referenceId, actorId)));
	}

	@Override
	public CatalogReservationResult releaseReservation(String referenceType, UUID referenceId,
			UUID actorId, UUID correlationId) {
		requireInvocation(actorId, correlationId);
		return correlations.withCorrelation(correlationId,
				() -> reservation(inventory.release(referenceType, referenceId, actorId)));
	}

	@Override
	public List<CatalogSalesItem> search(String query, int limit) {
		return queries.searchForSales(query, limit).stream().map(CatalogModuleApi::salesItem).toList();
	}

	@Override
	public List<CatalogSalesItem> quoteForSale(Collection<CatalogItemRequest> items) {
		return queries.quoteForSales(inputs(items)).stream().map(CatalogModuleApi::salesItem).toList();
	}

	@Override
	public List<CatalogInventoryMovement> consumeCounterSale(UUID saleId,
			Collection<CatalogItemRequest> items, UUID actorId, UUID correlationId) {
		Objects.requireNonNull(saleId, "Sale id is required");
		requireInvocation(actorId, correlationId);
		return correlations.withCorrelation(correlationId, () -> inventory.consumeCounterSale(
				saleId, inputs(items), actorId).stream().map(CatalogModuleApi::movement).toList());
	}

	private static List<StockItemInput> inputs(Collection<CatalogItemRequest> items) {
		if (items == null || items.isEmpty()) {
			throw new IllegalArgumentException("Catalog operation requires at least one item");
		}
		return items.stream().map(item -> {
			Objects.requireNonNull(item, "Catalog items cannot contain null");
			return new StockItemInput(item.productVariantId(), item.quantity());
		}).toList();
	}

	private static void requireInvocation(UUID actorId, UUID correlationId) {
		Objects.requireNonNull(actorId, "Catalog operation actor id is required");
		Objects.requireNonNull(correlationId, "Catalog operation correlation id is required");
	}

	private static CatalogProductSnapshot product(ProductView product) {
		return new CatalogProductSnapshot(product.id(), product.categoryId(), product.name(), product.brand(),
				product.active(), product.variants().stream().map(value -> variant(product, value)).toList());
	}

	private static CatalogVariantSnapshot variant(ProductView product, VariantView variant) {
		var price = variant.price() != null ? variant.price()
				: product.promotionalPrice() != null ? product.promotionalPrice() : product.price();
		return new CatalogVariantSnapshot(variant.id(), variant.sku(), variant.color(), variant.size(),
				variant.barcode(), price, variant.active());
	}

	private static CatalogReservationResult reservation(ReservationView reservation) {
		return new CatalogReservationResult(reservation.id(), reservation.referenceType(),
				reservation.referenceId(), reservation.status().name(), reservation.createdAt(),
				reservation.consumedAt(), reservation.releasedAt(), reservation.items().stream()
						.map(item -> new CatalogItemRequest(item.productVariantId(), item.quantity())).toList());
	}

	private static CatalogInventoryMovement movement(MovementView movement) {
		return new CatalogInventoryMovement(movement.id(), movement.productVariantId(), movement.type().name(),
				movement.quantity(), movement.previousQuantity(), movement.newQuantity(),
				movement.previousReservedQuantity(), movement.newReservedQuantity(), movement.referenceType(),
				movement.referenceId(), movement.createdAt());
	}

	private static CatalogSalesItem salesItem(com.spacefit.catalog.application.model.SalesItemView item) {
		return new CatalogSalesItem(item.productId(), item.productVariantId(), item.productName(), item.sku(),
				item.color(), item.size(), item.unitPrice(), item.unitCost(), item.availableQuantity(), item.sellable());
	}
}
