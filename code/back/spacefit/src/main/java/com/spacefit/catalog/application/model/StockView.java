package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.stock.Stock;

import java.time.Instant;
import java.util.UUID;

/**
 * View de leitura do saldo de estoque de uma variante de produto.
 *
 * @param id identificador do registro de estoque
 * @param productVariantId identificador da variante (SKU) à qual o estoque se refere
 * @param quantity quantidade física em estoque
 * @param reservedQuantity quantidade atualmente reservada (ex.: para pedidos em processamento)
 * @param availableQuantity quantidade disponível para venda (física menos reservada)
 * @param minimumStock quantidade mínima configurada como limiar de estoque baixo
 * @param lowStock indica se o item está abaixo do limiar de estoque mínimo
 * @param updatedAt instante da última atualização do registro de estoque
 */
public record StockView(UUID id, UUID productVariantId, long quantity, long reservedQuantity,
		long availableQuantity, long minimumStock, boolean lowStock, Instant updatedAt) {

	/**
	 * Cria uma {@code StockView} a partir de uma entidade de domínio {@link Stock}.
	 *
	 * @param stock entidade de estoque do domínio a ser convertida
	 * @return view correspondente ao estoque informado
	 */
	public static StockView from(Stock stock) {
		return new StockView(stock.id(), stock.productVariantId(), stock.quantity(), stock.reservedQuantity(),
				stock.availableQuantity(), stock.minimumStock(), stock.lowStock(), stock.updatedAt());
	}
}
