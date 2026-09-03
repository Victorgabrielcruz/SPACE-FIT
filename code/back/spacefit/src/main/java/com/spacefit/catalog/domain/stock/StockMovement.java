package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.TextValues;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class StockMovement {

	private final UUID id;
	private final UUID productVariantId;
	private final StockMovementType type;
	private final long quantity;
	private final long previousQuantity;
	private final long newQuantity;
	private final long previousReservedQuantity;
	private final long newReservedQuantity;
	private final String referenceType;
	private final UUID referenceId;
	private final String reason;
	private final UUID createdBy;
	private final Instant createdAt;

	private StockMovement(UUID id, UUID productVariantId, StockMovementType type, long quantity,
			long previousQuantity, long newQuantity, long previousReservedQuantity,
			long newReservedQuantity, String referenceType, UUID referenceId, String reason,
			UUID createdBy, Instant createdAt) {
		this.id = Objects.requireNonNull(id, "Movement id is required");
		this.productVariantId = Objects.requireNonNull(productVariantId, "Movement variant id is required");
		this.type = Objects.requireNonNull(type, "Movement type is required");
		if (quantity <= 0) {
			throw new DomainValidationException("Movement quantity must be positive");
		}
		validateStockState(previousQuantity, previousReservedQuantity);
		validateStockState(newQuantity, newReservedQuantity);
		this.quantity = quantity;
		this.previousQuantity = previousQuantity;
		this.newQuantity = newQuantity;
		this.previousReservedQuantity = previousReservedQuantity;
		this.newReservedQuantity = newReservedQuantity;
		if ((referenceType == null) != (referenceId == null)) {
			throw new DomainValidationException("Movement reference type and id must be provided together");
		}
		this.referenceType = referenceType == null ? null : StockReference.normalizeType(referenceType);
		this.referenceId = referenceId;
		this.reason = TextValues.optional(reason, 500, "Movement reason");
		this.createdBy = createdBy;
		this.createdAt = Objects.requireNonNull(createdAt, "Movement timestamp is required");
		validateSemantics();
	}

	public static StockMovement record(UUID id, UUID productVariantId, StockMovementType type,
			long quantity, long previousQuantity, long newQuantity, long previousReservedQuantity,
			long newReservedQuantity, String referenceType, UUID referenceId, String reason,
			UUID createdBy, Instant createdAt) {
		return new StockMovement(id, productVariantId, type, quantity, previousQuantity, newQuantity,
				previousReservedQuantity, newReservedQuantity, referenceType, referenceId, reason,
				createdBy, createdAt);
	}

	private void validateSemantics() {
		switch (type) {
			case ENTRY -> {
				requireDelta(quantity, 0);
				rejectReference();
				rejectReason();
			}
			case RETURN -> {
				requireDelta(quantity, 0);
				requireReference();
				requireReason();
			}
			case DAMAGE -> {
				requireDelta(-quantity, 0);
				rejectReference();
				requireReason();
			}
			case ADJUSTMENT -> {
				if (newReservedQuantity != previousReservedQuantity
						|| absoluteDifference(previousQuantity, newQuantity) != quantity) {
					throw invalidSemantics();
				}
				requireReason();
				rejectReference();
			}
			case RESERVATION -> {
				requireDelta(0, quantity);
				requireReference();
				rejectReason();
			}
			case RESERVATION_RELEASE -> {
				requireDelta(0, -quantity);
				requireReference();
				rejectReason();
			}
			case ONLINE_SALE -> {
				requireDelta(-quantity, -quantity);
				requireReference();
				rejectReason();
			}
			case COUNTER_SALE -> {
				requireDelta(-quantity, 0);
				requireReference();
				rejectReason();
			}
		}
	}

	private void requireDelta(long physicalDelta, long reservedDelta) {
		if (newQuantity - previousQuantity != physicalDelta
				|| newReservedQuantity - previousReservedQuantity != reservedDelta) {
			throw invalidSemantics();
		}
	}

	private void requireReference() {
		if (referenceType == null) {
			throw new DomainValidationException(type + " movement requires a reference");
		}
	}

	private void requireReason() {
		if (reason == null) {
			throw new DomainValidationException(type + " movement requires a reason");
		}
	}

	private void rejectReference() {
		if (referenceType != null) {
			throw new DomainValidationException(type + " movement does not accept a reference");
		}
	}

	private void rejectReason() {
		if (reason != null) {
			throw new DomainValidationException(type + " movement does not accept a reason");
		}
	}

	private DomainValidationException invalidSemantics() {
		return new DomainValidationException("Movement snapshots do not match " + type + " semantics");
	}

	private static void validateStockState(long quantity, long reserved) {
		if (quantity < 0 || reserved < 0 || reserved > quantity) {
			throw new DomainValidationException("Movement contains an invalid stock snapshot");
		}
	}

	private static long absoluteDifference(long first, long second) {
		return first >= second ? first - second : second - first;
	}

	public UUID id() { return id; }
	public UUID productVariantId() { return productVariantId; }
	public StockMovementType type() { return type; }
	public long quantity() { return quantity; }
	public long previousQuantity() { return previousQuantity; }
	public long newQuantity() { return newQuantity; }
	public long previousReservedQuantity() { return previousReservedQuantity; }
	public long newReservedQuantity() { return newReservedQuantity; }
	public String referenceType() { return referenceType; }
	public UUID referenceId() { return referenceId; }
	public String reason() { return reason; }
	public UUID createdBy() { return createdBy; }
	public Instant createdAt() { return createdAt; }
}
