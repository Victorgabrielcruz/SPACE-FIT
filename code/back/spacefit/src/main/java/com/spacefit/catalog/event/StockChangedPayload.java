package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Payload do evento {@link StockChangedEvent}, carregando os dados da movimentação de
 * estoque e o novo estado consolidado da variante afetada, sem expor entidades JPA.
 *
 * @param stockMovementId identificador da movimentação de estoque que originou a mudança
 * @param productVariantId identificador da variante de produto afetada
 * @param movementType tipo da movimentação (ex: {@code "SALE"}, {@code "RESTOCK"}), em maiúsculas
 * @param quantity quantidade movimentada, deve ser positiva
 * @param previousQuantity quantidade em estoque antes da movimentação
 * @param newQuantity quantidade em estoque após a movimentação
 * @param previousReservedQuantity quantidade reservada antes da movimentação
 * @param newReservedQuantity quantidade reservada após a movimentação
 * @param availableQuantity quantidade disponível resultante ({@code newQuantity - newReservedQuantity})
 * @param minimumStock nível mínimo de estoque configurado para a variante
 * @param referenceType tipo da referência externa relacionada à movimentação, opcional
 * @param referenceId identificador da referência externa relacionada à movimentação, opcional
 * @param changedAt instante em que a movimentação foi confirmada
 */
public record StockChangedPayload(UUID stockMovementId, UUID productVariantId,
		String movementType, long quantity, long previousQuantity, long newQuantity,
		long previousReservedQuantity, long newReservedQuantity, long availableQuantity,
		long minimumStock, String referenceType, UUID referenceId, Instant changedAt) {
	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public StockChangedPayload {
		stockMovementId = CatalogEventSupport.required(stockMovementId, "Stock movement id is required");
		productVariantId = CatalogEventSupport.required(productVariantId, "Variant id is required");
		movementType = Objects.requireNonNull(movementType, "Movement type is required");
		if (!movementType.matches("^[A-Z][A-Z0-9_]*$")) {
			throw new IllegalArgumentException("Movement type is invalid");
		}
		if (quantity <= 0 || previousQuantity < 0 || newQuantity < 0
				|| previousReservedQuantity < 0 || newReservedQuantity < 0
				|| availableQuantity != newQuantity - newReservedQuantity || minimumStock < 0) {
			throw new IllegalArgumentException("StockChanged quantities are inconsistent");
		}
		if ((referenceType == null) != (referenceId == null)) {
			throw new IllegalArgumentException("StockChanged reference must be complete");
		}
		changedAt = CatalogEventSupport.required(changedAt, "Stock change timestamp is required");
	}
}
