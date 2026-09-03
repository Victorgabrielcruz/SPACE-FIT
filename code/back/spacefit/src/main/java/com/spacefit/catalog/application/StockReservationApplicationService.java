package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.MovementView;
import com.spacefit.catalog.application.model.ReservationCommand;
import com.spacefit.catalog.application.model.ReservationView;
import com.spacefit.catalog.application.model.StockItemInput;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.StockMovementRepository;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.application.port.StockReservationRepository;
import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.stock.InsufficientStockException;
import com.spacefit.catalog.domain.stock.ReservationConflictException;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockMovementType;
import com.spacefit.catalog.domain.stock.StockReference;
import com.spacefit.catalog.domain.stock.StockReservation;
import com.spacefit.catalog.domain.stock.StockReservationItem;
import com.spacefit.catalog.domain.stock.StockReservationStatus;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class StockReservationApplicationService {

	private final StockReservationRepository reservations;
	private final StockRepository stocks;
	private final StockMovementRepository movements;
	private final CatalogIdGenerator ids;
	private final CatalogEventPublisher events;
	private final Clock clock;

	public StockReservationApplicationService(StockReservationRepository reservations,
			StockRepository stocks, StockMovementRepository movements,
			CatalogIdGenerator ids, CatalogEventPublisher events, Clock clock) {
		this.reservations = reservations;
		this.stocks = stocks;
		this.movements = movements;
		this.ids = ids;
		this.events = events;
		this.clock = clock;
	}

	@Transactional
	public ReservationView reserve(ReservationCommand command) {
		Objects.requireNonNull(command, "Reservation command is required");
		StockReference reference = new StockReference(command.referenceType(), command.referenceId());
		List<StockReservationItem> requestedItems = items(command.items());
		var existing = reservations.findByReferenceForUpdate(reference);
		if (existing.isPresent()) {
			existing.get().requireCompatible(requestedItems);
			return ReservationView.from(existing.get());
		}
		Instant now = clock.instant();
		StockReservation reservation = StockReservation.create(ids.generate(), reference, requestedItems, now);
		Map<UUID, Stock> lockedStocks = lockStocks(reservation.items());
		requireAvailable(lockedStocks, reservation.items());
		List<StockMovement> createdMovements = new ArrayList<>();
		for (StockReservationItem item : reservation.items()) {
			createdMovements.add(lockedStocks.get(item.productVariantId()).reserve(
					ids.generate(), item.quantity(), reference, command.actorId(), now));
		}
		stocks.saveAll(lockedStocks.values());
		movements.saveAll(createdMovements);
		StockReservation saved = reservations.save(reservation);
		publishStockChanges(lockedStocks, createdMovements);
		events.stockReserved(saved);
		return ReservationView.from(saved);
	}

	@Transactional
	public ReservationView consume(String referenceType, UUID referenceId, UUID actorId) {
		StockReference reference = new StockReference(referenceType, referenceId);
		StockReservation reservation = reservationForUpdate(reference);
		if (reservation.status() == StockReservationStatus.CONSUMED) {
			return ReservationView.from(reservation);
		}
		if (reservation.status() == StockReservationStatus.RELEASED) {
			reservation.consume(clock.instant());
		}
		Instant now = clock.instant();
		Map<UUID, Stock> lockedStocks = lockStocks(reservation.items());
		requireReserved(lockedStocks, reservation.items());
		List<StockMovement> createdMovements = new ArrayList<>();
		for (StockReservationItem item : reservation.items()) {
			createdMovements.add(lockedStocks.get(item.productVariantId()).consumeReservation(
					ids.generate(), item.quantity(), reference, actorId, now));
		}
		reservation.consume(now);
		stocks.saveAll(lockedStocks.values());
		movements.saveAll(createdMovements);
		StockReservation saved = reservations.save(reservation);
		publishStockChanges(lockedStocks, createdMovements);
		return ReservationView.from(saved);
	}

	@Transactional
	public ReservationView release(String referenceType, UUID referenceId, UUID actorId) {
		StockReference reference = new StockReference(referenceType, referenceId);
		StockReservation reservation = reservationForUpdate(reference);
		if (reservation.status() == StockReservationStatus.RELEASED) {
			return ReservationView.from(reservation);
		}
		if (reservation.status() == StockReservationStatus.CONSUMED) {
			reservation.release(clock.instant());
		}
		Instant now = clock.instant();
		Map<UUID, Stock> lockedStocks = lockStocks(reservation.items());
		requireReserved(lockedStocks, reservation.items());
		List<StockMovement> createdMovements = new ArrayList<>();
		for (StockReservationItem item : reservation.items()) {
			createdMovements.add(lockedStocks.get(item.productVariantId()).releaseReservation(
					ids.generate(), item.quantity(), reference, actorId, now));
		}
		reservation.release(now);
		stocks.saveAll(lockedStocks.values());
		movements.saveAll(createdMovements);
		StockReservation saved = reservations.save(reservation);
		publishStockChanges(lockedStocks, createdMovements);
		events.stockReleased(saved, "REQUESTED");
		return ReservationView.from(saved);
	}

	@Transactional
	public List<MovementView> consumeCounterSale(UUID saleId,
			Collection<StockItemInput> requestedItems, UUID actorId) {
		StockReference reference = new StockReference("COUNTER_SALE", saleId);
		List<StockReservationItem> normalizedItems = normalizeItems(requestedItems);
		List<StockMovement> existing = movements.findByReference(reference);
		if (!existing.isEmpty()) {
			requireSameCounterSaleItems(existing, normalizedItems);
			return existing.stream().map(MovementView::from).toList();
		}
		Instant now = clock.instant();
		Map<UUID, Stock> lockedStocks = lockStocks(normalizedItems);
		existing = movements.findByReference(reference);
		if (!existing.isEmpty()) {
			requireSameCounterSaleItems(existing, normalizedItems);
			return existing.stream().map(MovementView::from).toList();
		}
		requireAvailable(lockedStocks, normalizedItems);
		List<StockMovement> createdMovements = new ArrayList<>();
		for (StockReservationItem item : normalizedItems) {
			createdMovements.add(lockedStocks.get(item.productVariantId()).consumeCounterSale(
					ids.generate(), item.quantity(), reference, actorId, now));
		}
		stocks.saveAll(lockedStocks.values());
		movements.saveAll(createdMovements);
		publishStockChanges(lockedStocks, createdMovements);
		return createdMovements.stream().map(MovementView::from).toList();
	}

	private void publishStockChanges(Map<UUID, Stock> stocksByVariant,
			Collection<StockMovement> createdMovements) {
		createdMovements.forEach(movement ->
				events.stockChanged(stocksByVariant.get(movement.productVariantId()), movement));
	}

	private static void requireSameCounterSaleItems(List<StockMovement> existing,
			List<StockReservationItem> requested) {
		Map<UUID, Long> existingItems = new LinkedHashMap<>();
		for (StockMovement movement : existing) {
			if (movement.type() != StockMovementType.COUNTER_SALE) {
				throw new ReservationConflictException(
						"Counter sale reference is already used by another operation");
			}
			existingItems.put(movement.productVariantId(), movement.quantity());
		}
		Map<UUID, Long> requestedMap = new LinkedHashMap<>();
		requested.forEach(item -> requestedMap.put(item.productVariantId(), item.quantity()));
		if (!existingItems.equals(requestedMap)) {
			throw new ReservationConflictException(
					"Counter sale retry contains a different item set");
		}
	}

	private StockReservation reservationForUpdate(StockReference reference) {
		return reservations.findByReferenceForUpdate(reference)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Stock reservation", reference.id()));
	}

	private Map<UUID, Stock> lockStocks(Collection<StockReservationItem> items) {
		List<UUID> orderedIds = items.stream().map(StockReservationItem::productVariantId)
				.distinct().sorted(Comparator.comparing(UUID::toString)).toList();
		List<Stock> found = stocks.findByVariantIdsForUpdate(orderedIds);
		Map<UUID, Stock> byVariant = new LinkedHashMap<>();
		found.forEach(stock -> byVariant.put(stock.productVariantId(), stock));
		for (UUID variantId : orderedIds) {
			if (!byVariant.containsKey(variantId)) {
				throw new CatalogResourceNotFoundException("Stock for variant", variantId);
			}
		}
		return byVariant;
	}

	private static void requireAvailable(Map<UUID, Stock> stocks,
			Collection<StockReservationItem> items) {
		for (StockReservationItem item : items) {
			if (stocks.get(item.productVariantId()).availableQuantity() < item.quantity()) {
				throw new InsufficientStockException();
			}
		}
	}

	private static void requireReserved(Map<UUID, Stock> stocks,
			Collection<StockReservationItem> items) {
		for (StockReservationItem item : items) {
			if (stocks.get(item.productVariantId()).reservedQuantity() < item.quantity()) {
				throw new DomainValidationException("Reservation stock no longer matches its item set");
			}
		}
	}

	private static List<StockReservationItem> items(Collection<StockItemInput> source) {
		return normalizeItems(source);
	}

	private static List<StockReservationItem> normalizeItems(Collection<StockItemInput> source) {
		if (source == null || source.isEmpty()) {
			throw new DomainValidationException("Stock operation requires at least one item");
		}
		List<StockReservationItem> raw = source.stream().map(input -> {
			Objects.requireNonNull(input, "Stock items cannot contain null");
			return new StockReservationItem(input.productVariantId(), input.quantity());
		}).toList();
		return StockReservation.normalizeItems(raw);
	}
}
