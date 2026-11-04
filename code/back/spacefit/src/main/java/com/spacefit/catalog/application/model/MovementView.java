package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockMovementType;

import java.time.Instant;
import java.util.UUID;

/**
 * View de leitura de uma movimentação de estoque, registrando o histórico de alterações
 * de quantidade física e reservada de uma variante (auditoria de estoque).
 *
 * @param id identificador único da movimentação
 * @param productVariantId identificador da variante (SKU) à qual a movimentação se refere
 * @param type tipo da movimentação (entrada, saída, reserva, liberação, etc.)
 * @param quantity quantidade envolvida na movimentação
 * @param previousQuantity quantidade física em estoque antes da movimentação
 * @param newQuantity quantidade física em estoque após a movimentação
 * @param previousReservedQuantity quantidade reservada antes da movimentação
 * @param newReservedQuantity quantidade reservada após a movimentação
 * @param referenceType tipo do documento de referência que originou a movimentação (ex.: pedido, ajuste manual)
 * @param referenceId identificador do documento de referência que originou a movimentação
 * @param reason motivo/justificativa registrado para a movimentação
 * @param createdBy identificador do usuário/ator responsável pela movimentação
 * @param createdAt instante em que a movimentação foi registrada
 */
public record MovementView(UUID id, UUID productVariantId, StockMovementType type, long quantity,
		long previousQuantity, long newQuantity, long previousReservedQuantity,
		long newReservedQuantity, String referenceType, UUID referenceId, String reason,
        UUID createdBy, Instant createdAt, UUID originalMovementId) {

    /** Source compatibility for existing callers; historical rows have no original movement link. */
    public MovementView(UUID id, UUID variantId, StockMovementType type, long quantity, long before,
            long after, long reservedBefore, long reservedAfter, String referenceType, UUID referenceId,
            String reason, UUID actor, Instant at) {
        this(id,variantId,type,quantity,before,after,reservedBefore,reservedAfter,referenceType,referenceId,
                reason,actor,at,null);
    }

	/**
	 * Cria uma {@code MovementView} a partir de uma entidade de domínio {@link StockMovement}.
	 *
	 * @param movement entidade de movimentação de estoque do domínio a ser convertida
	 * @return view correspondente à movimentação informada
	 */
	public static MovementView from(StockMovement movement) {
		return new MovementView(movement.id(), movement.productVariantId(), movement.type(),
				movement.quantity(), movement.previousQuantity(), movement.newQuantity(),
				movement.previousReservedQuantity(), movement.newReservedQuantity(),
				movement.referenceType(), movement.referenceId(), movement.reason(),
                movement.createdBy(), movement.createdAt(), movement.originalMovementId());
	}
}
