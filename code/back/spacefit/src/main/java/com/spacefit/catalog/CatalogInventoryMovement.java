package com.spacefit.catalog;

import java.time.Instant;
import java.util.UUID;

/**
 * Comprovante de movimentação de estoque (stock ledger) retornado a uma operação autorizada de
 * outro módulo, registrando de forma imutável o efeito de uma alteração de quantidade ou de
 * quantidade reservada sobre uma variante de produto.
 *
 * @param movementId identificador único da movimentação de estoque
 * @param productVariantId identificador da variante de produto afetada
 * @param type tipo da movimentação (ex: entrada, saída, reserva, liberação)
 * @param quantity quantidade movimentada nesta operação
 * @param previousQuantity quantidade em estoque antes da movimentação
 * @param newQuantity quantidade em estoque após a movimentação
 * @param previousReservedQuantity quantidade reservada antes da movimentação
 * @param newReservedQuantity quantidade reservada após a movimentação
 * @param referenceType tipo da entidade de negócio que originou a movimentação (ex: "ORDER", "SALE")
 * @param referenceId identificador da entidade de negócio que originou a movimentação
 * @param occurredAt instante em que a movimentação ocorreu
 */
public record CatalogInventoryMovement(UUID movementId, UUID productVariantId, String type,
		long quantity, long previousQuantity, long newQuantity, long previousReservedQuantity,
		long newReservedQuantity, String referenceType, UUID referenceId, Instant occurredAt) {}
