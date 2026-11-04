package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.MovementView;
import com.spacefit.catalog.domain.stock.StockMovementType;

import java.time.Instant;
import java.util.UUID;

/**
 * Resposta retornada ao administrador com os dados de uma movimentação de estoque registrada
 * para uma variante de produto (ex: entrada, saída, reserva, ajuste).
 *
 * @param id                        identificador único (UUID) da movimentação
 * @param productVariantId          identificador (UUID) da variante do produto movimentada
 * @param type                      tipo da movimentação de estoque (ex: entrada, saída, ajuste)
 * @param quantity                  quantidade movimentada nesta operação
 * @param previousQuantity          quantidade física em estoque antes da movimentação
 * @param newQuantity               quantidade física em estoque após a movimentação
 * @param previousReservedQuantity quantidade reservada antes da movimentação
 * @param newReservedQuantity       quantidade reservada após a movimentação
 * @param referenceType             tipo da entidade de referência que originou a movimentação (ex: pedido)
 * @param referenceId               identificador (UUID) da entidade de referência que originou a movimentação
 * @param reason                    motivo ou observação informada para a movimentação
 * @param createdBy                 identificador (UUID) do usuário responsável pela movimentação
 * @param createdAt                 instante em que a movimentação foi registrada
 */
public record AdminMovementResponse(UUID id, UUID productVariantId, StockMovementType type, long quantity,
		long previousQuantity, long newQuantity, long previousReservedQuantity, long newReservedQuantity,
        String referenceType, UUID referenceId, String reason, UUID createdBy, Instant createdAt,
        UUID originalMovementId) {

	/**
	 * Converte a projeção de aplicação {@link MovementView} na resposta de API correspondente.
	 *
	 * @param view projeção com os dados da movimentação de estoque
	 * @return resposta de movimentação pronta para serialização
	 */
	static AdminMovementResponse from(MovementView view) {
		return new AdminMovementResponse(view.id(), view.productVariantId(), view.type(), view.quantity(),
				view.previousQuantity(), view.newQuantity(), view.previousReservedQuantity(),
				view.newReservedQuantity(), view.referenceType(), view.referenceId(), view.reason(),
                view.createdBy(), view.createdAt(), view.originalMovementId());
	}
}
