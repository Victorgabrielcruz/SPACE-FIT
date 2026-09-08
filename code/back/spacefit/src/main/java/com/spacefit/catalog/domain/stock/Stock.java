package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.DomainValidationException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class Stock {

	private final UUID id;
	private final UUID productVariantId;
	private long quantity;
	private long reservedQuantity;
	private long minimumStock;
	private Instant updatedAt;

	private Stock(UUID id, UUID productVariantId, long quantity, long reservedQuantity,
			long minimumStock, Instant updatedAt) {
		this.id = Objects.requireNonNull(id, "Stock id is required");
		this.productVariantId = Objects.requireNonNull(productVariantId, "Stock variant id is required");
		validateState(quantity, reservedQuantity, minimumStock);
		this.quantity = quantity;
		this.reservedQuantity = reservedQuantity;
		this.minimumStock = minimumStock;
		this.updatedAt = Objects.requireNonNull(updatedAt, "Stock update timestamp is required");
	}

	public static Stock create(UUID id, UUID productVariantId, Instant now) {
		return new Stock(id, productVariantId, 0, 0, 0, now);
	}

	public static Stock restore(UUID id, UUID productVariantId, long quantity,
			long reservedQuantity, long minimumStock, Instant updatedAt) {
		return new Stock(id, productVariantId, quantity, reservedQuantity, minimumStock, updatedAt);
	}

	public StockMovement entry(UUID movementId, long amount, UUID actorId, Instant now) {
		return entry(movementId, amount, null, actorId, now);
	}

	public StockMovement entry(UUID movementId, long amount, String reason, UUID actorId, Instant now) {
		return change(movementId, StockMovementType.ENTRY, amount,
				add(quantity, amount), reservedQuantity, null, reason, actorId, now);
	}

	public StockMovement returnStock(UUID movementId, long amount, StockReference reference,
			String reason, UUID actorId, Instant now) {
		Objects.requireNonNull(reference, "Return reference is required");
		return change(movementId, StockMovementType.RETURN, amount,
				add(quantity, amount), reservedQuantity, reference, reason, actorId, now);
	}

	public StockMovement recordDamage(UUID movementId, long amount, String reason,
			UUID actorId, Instant now) {
		requireAvailable(amount);
		return change(movementId, StockMovementType.DAMAGE, amount,
				quantity - amount, reservedQuantity, null, reason, actorId, now);
	}

	public StockMovement manualExit(UUID movementId, long amount, String reason,
			UUID actorId, Instant now) {
		requireAvailable(amount);
		return change(movementId, StockMovementType.MANUAL_EXIT, amount,
				quantity - amount, reservedQuantity, null, reason, actorId, now);
	}

	public StockMovement adjust(UUID movementId, long targetQuantity, String reason,
			UUID actorId, Instant now) {
		if (targetQuantity < reservedQuantity) {
			throw new DomainValidationException("Adjusted quantity cannot be lower than reserved quantity");
		}
		long magnitude = absoluteDifference(quantity, targetQuantity);
		if (magnitude == 0) {
			throw new DomainValidationException("Stock adjustment cannot be a no-op");
		}
		return change(movementId, StockMovementType.ADJUSTMENT, magnitude,
				targetQuantity, reservedQuantity, null, reason, actorId, now);
	}

	public StockMovement reserve(UUID movementId, long amount, StockReference reference,
			UUID actorId, Instant now) {
		Objects.requireNonNull(reference, "Reservation reference is required");
		requireAvailable(amount);
		return change(movementId, StockMovementType.RESERVATION, amount,
				quantity, add(reservedQuantity, amount), reference, null, actorId, now);
	}

	public StockMovement releaseReservation(UUID movementId, long amount, StockReference reference,
			UUID actorId, Instant now) {
		Objects.requireNonNull(reference, "Reservation reference is required");
		requirePositive(amount);
		if (amount > reservedQuantity) {
			throw new DomainValidationException("Cannot release more than the reserved quantity");
		}
		return change(movementId, StockMovementType.RESERVATION_RELEASE, amount,
				quantity, reservedQuantity - amount, reference, null, actorId, now);
	}

	public StockMovement consumeReservation(UUID movementId, long amount, StockReference reference,
			UUID actorId, Instant now) {
		Objects.requireNonNull(reference, "Sale reference is required");
		requirePositive(amount);
		if (amount > reservedQuantity) {
			throw new DomainValidationException("Cannot consume more than the reserved quantity");
		}
		return change(movementId, StockMovementType.ONLINE_SALE, amount,
				quantity - amount, reservedQuantity - amount, reference, null, actorId, now);
	}

	public StockMovement consumeCounterSale(UUID movementId, long amount, StockReference reference,
			UUID actorId, Instant now) {
		Objects.requireNonNull(reference, "Counter sale reference is required");
		requireAvailable(amount);
		return change(movementId, StockMovementType.COUNTER_SALE, amount,
				quantity - amount, reservedQuantity, reference, null, actorId, now);
	}

	public void updateMinimumStock(long minimumStock, Instant now) {
		if (minimumStock < 0) {
			throw new DomainValidationException("Minimum stock cannot be negative");
		}
		if (this.minimumStock != minimumStock) {
			requireMutationTime(now);
			this.minimumStock = minimumStock;
			this.updatedAt = now;
		}
	}

	private StockMovement change(UUID movementId, StockMovementType type, long amount,
			long newQuantity, long newReserved, StockReference reference, String reason,
			UUID actorId, Instant now) {
		requirePositive(amount);
		requireMutationTime(now);
		validateState(newQuantity, newReserved, minimumStock);
		StockMovement movement = StockMovement.record(movementId, productVariantId, type, amount,
				quantity, newQuantity, reservedQuantity, newReserved,
				reference == null ? null : reference.type(), reference == null ? null : reference.id(),
				reason, actorId, now);
		quantity = newQuantity;
		reservedQuantity = newReserved;
		updatedAt = now;
		return movement;
	}

	private void requireAvailable(long amount) {
		requirePositive(amount);
		if (amount > availableQuantity()) {
			throw new InsufficientStockException();
		}
	}

	private static void requirePositive(long amount) {
		if (amount <= 0) {
			throw new DomainValidationException("Stock amount must be positive");
		}
	}

	private void requireMutationTime(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Stock update timestamp cannot move backwards");
		}
	}

	private static long add(long current, long amount) {
		requirePositive(amount);
		try {
			return Math.addExact(current, amount);
		} catch (ArithmeticException exception) {
			throw new DomainValidationException("Stock quantity exceeds the supported range");
		}
	}

	private static long absoluteDifference(long first, long second) {
		if (second < 0) {
			throw new DomainValidationException("Stock quantity cannot be negative");
		}
		return first >= second ? first - second : second - first;
	}

	private static void validateState(long quantity, long reservedQuantity, long minimumStock) {
		if (quantity < 0 || reservedQuantity < 0 || minimumStock < 0 || reservedQuantity > quantity) {
			throw new DomainValidationException("Stock state is invalid");
		}
	}

	public UUID id() { return id; }
	public UUID productVariantId() { return productVariantId; }
	public long quantity() { return quantity; }
	public long reservedQuantity() { return reservedQuantity; }
	public long minimumStock() { return minimumStock; }
	public long availableQuantity() { return quantity - reservedQuantity; }
	public boolean lowStock() { return availableQuantity() <= minimumStock; }
	public Instant updatedAt() { return updatedAt; }
}
