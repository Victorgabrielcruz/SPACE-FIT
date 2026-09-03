package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.DomainValidationException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class StockReservation {

	private final UUID id;
	private final StockReference reference;
	private StockReservationStatus status;
	private final Instant createdAt;
	private Instant consumedAt;
	private Instant releasedAt;
	private final List<StockReservationItem> items;

	private StockReservation(UUID id, StockReference reference, StockReservationStatus status,
			Instant createdAt, Instant consumedAt, Instant releasedAt,
			Collection<StockReservationItem> items) {
		this.id = Objects.requireNonNull(id, "Reservation id is required");
		this.reference = Objects.requireNonNull(reference, "Reservation reference is required");
		this.status = Objects.requireNonNull(status, "Reservation status is required");
		this.createdAt = Objects.requireNonNull(createdAt, "Reservation creation timestamp is required");
		this.consumedAt = consumedAt;
		this.releasedAt = releasedAt;
		this.items = normalizeItems(items);
		validateTerminalState();
	}

	public static StockReservation create(UUID id, StockReference reference,
			Collection<StockReservationItem> items, Instant now) {
		return new StockReservation(id, reference, StockReservationStatus.RESERVED,
				now, null, null, items);
	}

	public static StockReservation restore(UUID id, StockReference reference,
			StockReservationStatus status, Instant createdAt, Instant consumedAt,
			Instant releasedAt, Collection<StockReservationItem> items) {
		return new StockReservation(id, reference, status, createdAt, consumedAt, releasedAt, items);
	}

	public void requireCompatible(Collection<StockReservationItem> requestedItems) {
		if (!items.equals(normalizeItems(requestedItems))) {
			throw new ReservationConflictException("Reservation retry contains a different item set");
		}
	}

	public boolean consume(Instant now) {
		if (status == StockReservationStatus.CONSUMED) {
			return false;
		}
		if (status == StockReservationStatus.RELEASED) {
			throw new ReservationConflictException("Released reservation cannot be consumed");
		}
		requireTerminalTime(now);
		status = StockReservationStatus.CONSUMED;
		consumedAt = now;
		return true;
	}

	public boolean release(Instant now) {
		if (status == StockReservationStatus.RELEASED) {
			return false;
		}
		if (status == StockReservationStatus.CONSUMED) {
			throw new ReservationConflictException("Consumed reservation cannot be released");
		}
		requireTerminalTime(now);
		status = StockReservationStatus.RELEASED;
		releasedAt = now;
		return true;
	}

	private ArrayList<StockReservationItem> normalizeItems(Collection<StockReservationItem> source) {
		if (source == null || source.isEmpty()) {
			throw new DomainValidationException("Reservation requires at least one item");
		}
		Map<UUID, Long> grouped = new LinkedHashMap<>();
		for (StockReservationItem item : source) {
			Objects.requireNonNull(item, "Reservation items cannot contain null");
			try {
				grouped.merge(item.productVariantId(), item.quantity(), Math::addExact);
			} catch (ArithmeticException exception) {
				throw new DomainValidationException("Reservation item quantity exceeds the supported range");
			}
		}
		return grouped.entrySet().stream()
				.map(entry -> new StockReservationItem(entry.getKey(), entry.getValue()))
				.sorted(Comparator.comparing(item -> item.productVariantId().toString()))
				.collect(java.util.stream.Collectors.toCollection(ArrayList::new));
	}

	private void validateTerminalState() {
		if (consumedAt != null && consumedAt.isBefore(createdAt)
				|| releasedAt != null && releasedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Reservation terminal timestamp cannot precede creation");
		}
		if (status == StockReservationStatus.RESERVED && (consumedAt != null || releasedAt != null)
				|| status == StockReservationStatus.CONSUMED && (consumedAt == null || releasedAt != null)
				|| status == StockReservationStatus.RELEASED && (releasedAt == null || consumedAt != null)) {
			throw new DomainValidationException("Reservation status and timestamps are inconsistent");
		}
	}

	private void requireTerminalTime(Instant now) {
		Objects.requireNonNull(now, "Reservation terminal timestamp is required");
		if (now.isBefore(createdAt)) {
			throw new DomainValidationException("Reservation terminal timestamp cannot precede creation");
		}
	}

	public UUID id() { return id; }
	public StockReference reference() { return reference; }
	public String referenceType() { return reference.type(); }
	public UUID referenceId() { return reference.id(); }
	public StockReservationStatus status() { return status; }
	public Instant createdAt() { return createdAt; }
	public Instant consumedAt() { return consumedAt; }
	public Instant releasedAt() { return releasedAt; }
	public List<StockReservationItem> items() { return List.copyOf(items); }
}
