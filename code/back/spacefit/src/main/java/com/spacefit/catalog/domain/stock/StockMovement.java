package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.TextValues;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Registro imutável e append-only de uma movimentação de estoque para uma
 * variante de produto. Armazena os snapshots de quantidade física e reservada
 * antes e depois da operação, permitindo reconstruir o histórico completo do
 * estoque e auditar cada alteração. A semântica de cada {@link StockMovementType}
 * é validada na construção, garantindo que os deltas de quantidade e a presença
 * de referência/motivo sejam consistentes com o tipo da movimentação.
 */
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
    private final UUID originalMovementId;

	/**
	 * Constrói e valida o registro de movimentação de estoque, verificando os
	 * snapshots de quantidade e a semântica esperada para o tipo informado.
	 *
	 * @param id identificador da movimentação
	 * @param productVariantId identificador da variante de produto afetada
	 * @param type tipo de movimentação de estoque
	 * @param quantity quantidade movimentada, deve ser positiva
	 * @param previousQuantity quantidade física antes da operação
	 * @param newQuantity quantidade física depois da operação
	 * @param previousReservedQuantity quantidade reservada antes da operação
	 * @param newReservedQuantity quantidade reservada depois da operação
	 * @param referenceType tipo da referência externa associada, se houver
	 * @param referenceId identificador da referência externa associada, se houver
	 * @param reason motivo da movimentação, quando exigido pelo tipo
	 * @param createdBy identificador do ator responsável pela movimentação
	 * @param createdAt instante em que a movimentação ocorreu
	 * @throws DomainValidationException se algum campo obrigatório estiver ausente,
	 *         a quantidade não for positiva, os snapshots forem inconsistentes ou
	 *         a combinação de referência/motivo não corresponder à semântica do tipo
	 */
	private StockMovement(UUID id, UUID productVariantId, StockMovementType type, long quantity,
			long previousQuantity, long newQuantity, long previousReservedQuantity,
			long newReservedQuantity, String referenceType, UUID referenceId, String reason,
            UUID createdBy, Instant createdAt, UUID originalMovementId, boolean restoring) {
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
        this.originalMovementId = originalMovementId;
		validateSemantics();
        if (!restoring || type != StockMovementType.RETURN) validateCause();
	}

	/**
	 * Cria e registra uma nova movimentação de estoque a partir dos snapshots
	 * de quantidade antes e depois da operação.
	 *
	 * @param id identificador da movimentação
	 * @param productVariantId identificador da variante de produto afetada
	 * @param type tipo de movimentação de estoque
	 * @param quantity quantidade movimentada, deve ser positiva
	 * @param previousQuantity quantidade física antes da operação
	 * @param newQuantity quantidade física depois da operação
	 * @param previousReservedQuantity quantidade reservada antes da operação
	 * @param newReservedQuantity quantidade reservada depois da operação
	 * @param referenceType tipo da referência externa associada, se houver
	 * @param referenceId identificador da referência externa associada, se houver
	 * @param reason motivo da movimentação, quando exigido pelo tipo
	 * @param createdBy identificador do ator responsável pela movimentação
	 * @param createdAt instante em que a movimentação ocorreu
	 * @return a movimentação de estoque criada
	 * @throws DomainValidationException se os dados informados forem inconsistentes
	 *         com a semântica esperada para o tipo de movimentação
	 */
	public static StockMovement record(UUID id, UUID productVariantId, StockMovementType type,
			long quantity, long previousQuantity, long newQuantity, long previousReservedQuantity,
			long newReservedQuantity, String referenceType, UUID referenceId, String reason,
			UUID createdBy, Instant createdAt) {
		return new StockMovement(id, productVariantId, type, quantity, previousQuantity, newQuantity,
				previousReservedQuantity, newReservedQuantity, referenceType, referenceId, reason,
                createdBy, createdAt, null, false);
	}

    /** Dedicated domain construction; callers must establish authorized business cause. */
    public static StockMovement causal(UUID id, UUID variantId, StockMovementType type, long quantity,
            long before, long after, long reservedBefore, long reservedAfter, StockReference cause,
            UUID originalMovementId, String reason, UUID actor, Instant at) {
        if (!type.isProtectedEffect()) throw new DomainValidationException("Protected effect required");
        Objects.requireNonNull(cause, "Causal reference required");
        return new StockMovement(id, variantId, type, quantity, before, after, reservedBefore, reservedAfter,
                cause.type(), cause.id(), reason, actor, at, originalMovementId, false);
    }

    /** Persistence-only reconstitution keeps pre-migration RETURN history readable. */
    public static StockMovement restore(UUID id, UUID variantId, StockMovementType type, long quantity,
            long before, long after, long reservedBefore, long reservedAfter, String referenceType,
            UUID referenceId, String reason, UUID actor, Instant at, UUID originalMovementId) {
        return new StockMovement(id, variantId, type, quantity, before, after, reservedBefore, reservedAfter,
                referenceType, referenceId, reason, actor, at, originalMovementId, true);
    }

    private void validateCause() {
        String expected = switch (type) {
            case RETURN -> "RETURN_ITEM";
            case ONLINE_SALE_REVERSAL -> "CANCELLATION";
            case EXCHANGE_FULFILLMENT -> "EXCHANGE";
            default -> null;
        };
        if (expected != null && (!expected.equals(referenceType) || referenceId == null))
            throw new DomainValidationException(type + " requires its canonical causal reference");
        if ((type == StockMovementType.ONLINE_SALE_REVERSAL) != (originalMovementId != null))
            throw new DomainValidationException("Original sale movement is required only for reversal");
        if (id.equals(originalMovementId)) throw new DomainValidationException("Movement cannot reverse itself");
    }

	/**
	 * Valida se os deltas de quantidade física/reservada e a presença de
	 * referência/motivo correspondem à semântica de negócio esperada para o
	 * {@link StockMovementType} desta movimentação.
	 *
	 * @throws DomainValidationException se a semântica esperada para o tipo não for respeitada
	 */
	private void validateSemantics() {
		switch (type) {
			case ENTRY -> {
				requireDelta(quantity, 0);
				rejectReference();
			}
			case RETURN -> {
				requireDelta(quantity, 0);
				requireReference();
				requireReason();
			}
            case ONLINE_SALE_REVERSAL -> {
                requireDelta(quantity, 0); requireReference(); rejectReason();
            }
            case EXCHANGE_FULFILLMENT -> {
                requireDelta(-quantity, -quantity); requireReference(); rejectReason();
            }
			case MANUAL_EXIT, DAMAGE -> {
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

	/** Verifica se a variação de quantidade física e reservada corresponde à esperada para o tipo. */
	private void requireDelta(long physicalDelta, long reservedDelta) {
		if (newQuantity - previousQuantity != physicalDelta
				|| newReservedQuantity - previousReservedQuantity != reservedDelta) {
			throw invalidSemantics();
		}
	}

	/** Garante que a movimentação possui uma referência externa, quando exigida pelo tipo. */
	private void requireReference() {
		if (referenceType == null) {
			throw new DomainValidationException(type + " movement requires a reference");
		}
	}

	/** Garante que a movimentação possui um motivo informado, quando exigido pelo tipo. */
	private void requireReason() {
		if (reason == null) {
			throw new DomainValidationException(type + " movement requires a reason");
		}
	}

	/** Garante que a movimentação não possui referência externa, quando não aceita pelo tipo. */
	private void rejectReference() {
		if (referenceType != null) {
			throw new DomainValidationException(type + " movement does not accept a reference");
		}
	}

	/** Garante que a movimentação não possui motivo informado, quando não aceito pelo tipo. */
	private void rejectReason() {
		if (reason != null) {
			throw new DomainValidationException(type + " movement does not accept a reason");
		}
	}

	/** Cria a exceção padrão de semântica de movimentação inválida para o tipo atual. */
	private DomainValidationException invalidSemantics() {
		return new DomainValidationException("Movement snapshots do not match " + type + " semantics");
	}

	/** Valida que o par quantidade física/reservada representa um estado de estoque coerente. */
	private static void validateStockState(long quantity, long reserved) {
		if (quantity < 0 || reserved < 0 || reserved > quantity) {
			throw new DomainValidationException("Movement contains an invalid stock snapshot");
		}
	}

	/** Calcula a diferença absoluta entre dois valores. */
	private static long absoluteDifference(long first, long second) {
		return first >= second ? first - second : second - first;
	}

	/** Retorna o identificador da movimentação. */
	public UUID id() { return id; }
	/** Retorna o identificador da variante de produto afetada. */
	public UUID productVariantId() { return productVariantId; }
	/** Retorna o tipo desta movimentação de estoque. */
	public StockMovementType type() { return type; }
	/** Retorna a quantidade movimentada. */
	public long quantity() { return quantity; }
	/** Retorna a quantidade física antes da movimentação. */
	public long previousQuantity() { return previousQuantity; }
	/** Retorna a quantidade física depois da movimentação. */
	public long newQuantity() { return newQuantity; }
	/** Retorna a quantidade reservada antes da movimentação. */
	public long previousReservedQuantity() { return previousReservedQuantity; }
	/** Retorna a quantidade reservada depois da movimentação. */
	public long newReservedQuantity() { return newReservedQuantity; }
	/** Retorna o tipo da referência externa associada, ou {@code null} se não houver. */
	public String referenceType() { return referenceType; }
	/** Retorna o identificador da referência externa associada, ou {@code null} se não houver. */
	public UUID referenceId() { return referenceId; }
	/** Retorna o motivo informado para a movimentação, ou {@code null} se não exigido. */
	public String reason() { return reason; }
	/** Retorna o identificador do ator responsável pela movimentação. */
	public UUID createdBy() { return createdBy; }
	/** Retorna o instante em que a movimentação ocorreu. */
	public Instant createdAt() { return createdAt; }
    public UUID originalMovementId() { return originalMovementId; }
}
