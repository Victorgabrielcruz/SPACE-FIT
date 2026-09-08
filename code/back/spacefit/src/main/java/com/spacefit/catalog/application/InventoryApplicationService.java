package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.MovementSearchCriteria;
import com.spacefit.catalog.application.model.MovementView;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.application.model.StockView;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.CatalogSecurityContext;
import com.spacefit.catalog.application.port.StockMovementRepository;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockMovementType;
import com.spacefit.catalog.domain.stock.StockReference;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.Clock;
import java.util.List;
import java.util.Collection;
import java.util.Objects;
import java.util.UUID;

public class InventoryApplicationService {

	private final StockRepository stocks;
	private final StockMovementRepository movements;
	private final CatalogIdGenerator ids;
	private final CatalogEventPublisher events;
	private final CatalogSecurityContext security;
	private final Clock clock;

	public InventoryApplicationService(StockRepository stocks, StockMovementRepository movements,
			CatalogIdGenerator ids, CatalogEventPublisher events, CatalogSecurityContext security, Clock clock) {
		this.stocks = stocks;
		this.movements = movements;
		this.ids = ids;
		this.events = events;
		this.security = security;
		this.clock = clock;
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_ADMIN_MOVEMENT_PERMISSION)
	public MovementView record(UUID variantId, StockMovementType type, long amount,
			String referenceType, UUID referenceId, String reason) {
		UUID actorId = security.requireActorId();
		Stock stock = stockForUpdate(variantId);
		StockReference reference = optionalReference(referenceType, referenceId);
		StockMovement movement = switch (Objects.requireNonNull(type, "Movement type is required")) {
			case ENTRY -> stock.entry(ids.generate(), amount, actorId, clock.instant());
			case RETURN -> stock.returnStock(ids.generate(), amount, requireReference(reference),
					reason, actorId, clock.instant());
			case DAMAGE -> stock.recordDamage(ids.generate(), amount, reason, actorId, clock.instant());
			default -> throw new DomainValidationException(
					"Movement type must be executed by its dedicated business operation");
		};
		Stock savedStock = stocks.save(stock);
		StockMovement savedMovement = movements.save(movement);
		events.stockChanged(savedStock, savedMovement);
		return MovementView.from(savedMovement);
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_STOCK_ADJUST)
	public MovementView adjust(UUID variantId, long targetQuantity, String reason) {
		UUID actorId = security.requireActorId();
		Stock stock = stockForUpdate(variantId);
		long previousQuantity = stock.quantity();
		StockMovement movement = stock.adjust(ids.generate(), targetQuantity, reason, actorId, clock.instant());
		Stock savedStock = stocks.save(stock);
		StockMovement savedMovement = movements.save(movement);
		events.stockChanged(savedStock, savedMovement);
		security.audit("STOCK_ADJUSTED", "STOCK", savedStock.id(), java.util.Map.of(
				"reason", reason.trim(),
				"previousQuantity", Long.toString(previousQuantity),
				"newQuantity", Long.toString(savedStock.quantity()),
				"productVariantId", savedStock.productVariantId().toString()));
		return MovementView.from(savedMovement);
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_STOCK_ADJUST)
	public StockView updateMinimum(UUID variantId, long minimumStock) {
		Stock stock = stockForUpdate(variantId);
		stock.updateMinimumStock(minimumStock, clock.instant());
		return StockView.from(stocks.save(stock));
	}

	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_STOCK_READ)
	public StockView get(UUID variantId) {
		Objects.requireNonNull(variantId, "Variant id is required");
		return StockView.from(stocks.findByVariantId(variantId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Stock for variant", variantId)));
	}

	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_STOCK_READ)
	public List<StockView> lowStock() {
		return stocks.findLowStock().stream().map(StockView::from).toList();
	}

	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_STOCK_READ)
	public List<StockView> list(Collection<UUID> variantIds) {
		if (variantIds == null || variantIds.isEmpty()) {
			throw new DomainValidationException("At least one variant id is required");
		}
		List<UUID> requested = variantIds.stream().distinct().toList();
		List<Stock> found = stocks.findByVariantIds(requested);
		if (found.size() != requested.size()) {
			java.util.Set<UUID> available = found.stream().map(Stock::productVariantId)
					.collect(java.util.stream.Collectors.toSet());
			UUID missing = requested.stream().filter(id -> !available.contains(id)).findFirst().orElseThrow();
			throw new CatalogResourceNotFoundException("Stock for variant", missing);
		}
		return found.stream().map(StockView::from).toList();
	}

	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_STOCK_MOVEMENT_READ)
	public PageResult<MovementView> movements(MovementSearchCriteria criteria, PageRequest pageRequest) {
		PageResult<StockMovement> result = movements.search(criteria, pageRequest);
		return new PageResult<>(result.content().stream().map(MovementView::from).toList(),
				result.page(), result.size(), result.totalElements());
	}

	private Stock stockForUpdate(UUID variantId) {
		Objects.requireNonNull(variantId, "Variant id is required");
		return stocks.findByVariantIdForUpdate(variantId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Stock for variant", variantId));
	}

	private static StockReference optionalReference(String type, UUID id) {
		if (type == null && id == null) {
			return null;
		}
		if (type == null || id == null) {
			throw new DomainValidationException("Reference type and id must be provided together");
		}
		return new StockReference(type, id);
	}

	private static StockReference requireReference(StockReference reference) {
		if (reference == null) {
			throw new DomainValidationException("Movement reference is required");
		}
		return reference;
	}
}
