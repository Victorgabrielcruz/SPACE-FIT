package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.StockView;

import java.time.Instant;
import java.util.UUID;

/**
 * Resposta retornada ao administrador com os dados de estoque de uma variante de produto.
 *
 * @param id                identificador único (UUID) do registro de estoque
 * @param productVariantId  identificador (UUID) da variante do produto associada ao estoque
 * @param quantity          quantidade física em estoque
 * @param reservedQuantity  quantidade reservada (ex: em pedidos pendentes)
 * @param availableQuantity quantidade disponível para venda (física menos reservada)
 * @param minimumStock      quantidade mínima configurada para alerta de estoque baixo
 * @param lowStock          indica se o estoque está abaixo do mínimo configurado
 * @param updatedAt         instante da última atualização do estoque
 */
public record AdminStockResponse(UUID id, UUID productVariantId, long quantity, long reservedQuantity,
		long availableQuantity, long minimumStock, boolean lowStock, Instant updatedAt) {

	/**
	 * Converte a projeção de aplicação {@link StockView} na resposta de API correspondente.
	 *
	 * @param view projeção com os dados de estoque da variante
	 * @return resposta de estoque pronta para serialização
	 */
	static AdminStockResponse from(StockView view) {
		return new AdminStockResponse(view.id(), view.productVariantId(), view.quantity(), view.reservedQuantity(),
				view.availableQuantity(), view.minimumStock(), view.lowStock(), view.updatedAt());
	}
}
